// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import Cratis.Chronicle.Contracts.EventStores.Eventstores
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import Cratis.Chronicle.Contracts.Seeding.Seeding
import io.cratis.chronicle.artifacts.ArtifactActivator
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleServices
import io.cratis.chronicle.connection.ConnectionLifecycle
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.grpc.Status
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import io.cratis.chronicle.captures.ICapture
import io.cratis.chronicle.webhooks.IWebhookDefiner
import io.cratis.chronicle.webhooks.IWebhookDefinitionBuilder
import io.cratis.chronicle.webhooks.Webhook
import Cratis.Chronicle.Contracts.Captures.CapturesOuterClass
import Cratis.Chronicle.Contracts.Observation.Webhooks.ObservationWebhooks
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

@EventType
private data class RegistrationEvent(val value: String)

@Reactor
private class ReadyReactor {
    fun on(event: RegistrationEvent) = Unit
}

@Reactor
private class DelayedReactor {
    fun on(event: RegistrationEvent) = Unit
}

private class RegistrationSeeder : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventSource("order-1", listOf(RegistrationEvent("placed")))
    }
}

@Webhook(targetUrl = "https://example.com/hook")
private class RegistrationWebhook : IWebhookDefiner {
    override fun define(builder: IWebhookDefinitionBuilder) = Unit
}

// Listed before it is saved: this id reads differently with the earlier client's byte order.
private class RegistrationCapture : ICapture {
    override val id = "00112233-4455-6677-8899-aabbccddeeff"
    override val declaration = "declaration"
}

private val registrationAccepted = Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

@OptIn(ExperimentalCoroutinesApi::class)
class AutomaticArtifactRegistrationTests {
    @ParameterizedTest
    @EnumSource(value = Status.Code::class, names = ["UNAVAILABLE", "DEADLINE_EXCEEDED"])
    fun `recovers on the same connection with capped backoff`(code: Status.Code) = runTest {
        val kernel = Kernel()
        val expectedAttempts = listOf(0L, 1_000L, 3_000L, 7_000L, 15_000L, 31_000L, 61_000L, 91_000L)
        val attempts = mutableListOf<Long>()
        val status = code.toStatus()
        coEvery { kernel.services.eventTypes.registerEventTypes(any(), any()) } coAnswers {
            attempts += testScheduler.currentTime
            if (attempts.size < expectedAttempts.size) {
                if (code == Status.Code.UNAVAILABLE) throw status.asRuntimeException()
                throw IllegalStateException("could not register", status.asException())
            }
            registrationAccepted
        }

        clientFor(kernel).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            store.awaitRegistration()
            assertFalse(store.automaticRegistrationCompleted.value)

            advanceTimeBy(expectedAttempts.last())
            runCurrent()

            assertEquals(expectedAttempts, attempts)
            assertTrue(store.automaticRegistrationCompleted.value)
        }
    }

    @Test
    fun `a permanent failure releases the first attempt but leaves registration incomplete`() = runTest {
        val kernel = Kernel()
        var attempts = 0
        coEvery { kernel.services.eventTypes.registerEventTypes(any(), any()) } coAnswers {
            attempts++
            throw Status.PERMISSION_DENIED.asRuntimeException()
        }

        clientFor(kernel).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            store.awaitRegistration()
            advanceTimeBy(120_000)
            runCurrent()

            assertEquals(1, attempts)
            assertFalse(store.automaticRegistrationCompleted.value)
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `closing the client cancels a pending retry or an in-flight pass`(suspendPass: Boolean) = runTest {
        val kernel = Kernel()
        var attempts = 0
        var cancelled = false
        coEvery { kernel.services.eventTypes.registerEventTypes(any(), any()) } coAnswers {
            attempts++
            if (!suspendPass) throw Status.UNAVAILABLE.asRuntimeException()
            try {
                awaitCancellation()
            } finally {
                cancelled = true
            }
        }

        clientFor(kernel).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            assertEquals(1, attempts)

            client.close()
            runCurrent()
            assertEquals(suspendPass, cancelled)
            advanceTimeBy(120_000)
            runCurrent()

            assertEquals(1, attempts)
            assertFalse(store.automaticRegistrationCompleted.value)
        }
    }

    @Test
    fun `a new connection cancels the old retry and starts its own pass immediately`() = runTest {
        val kernel = Kernel()
        val attempts = mutableListOf<String>()
        coEvery { kernel.services.eventTypes.registerEventTypes(any(), any()) } coAnswers {
            attempts += kernel.lifecycle.connectionId
            if (attempts.size == 1) throw Status.UNAVAILABLE.asRuntimeException()
            registrationAccepted
        }

        clientFor(kernel).use { client ->
            val store = client.getEventStore("orders")
            val first = kernel.connect()
            runCurrent()
            advanceTimeBy(500)
            kernel.lifecycle.markDisconnected()
            val second = kernel.connect()
            runCurrent()

            assertEquals(listOf(first, second), attempts)
            assertTrue(store.automaticRegistrationCompleted.value)
            advanceTimeBy(30_000)
            runCurrent()
            assertEquals(listOf(first, second), attempts)
        }
    }

    @Test
    fun `refusals of work done while starting do not stop what comes after them`() = runTest {
        val kernel = Kernel()
        val options = ChronicleOptions.development().copy(
            artifacts = KnownClientArtifacts(
                RegistrationEvent::class,
                RegistrationWebhook::class,
                RegistrationCapture::class,
                RegistrationSeeder::class
            )
        )
        coEvery { kernel.services.eventStores.ensureEventStore(any(), any()) } returns
            Eventstores.CommandResult.getDefaultInstance()
        coEvery { kernel.services.webhooks.addWebhooks(any(), any()) } returns
            ObservationWebhooks.CommandResult.getDefaultInstance()
        coEvery { kernel.services.captures.getCaptures(any(), any()) } returns
            CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance()
        coEvery { kernel.services.eventSeeding.seedEvents(any(), any()) } returns Seeding.CommandResult.getDefaultInstance()

        clientFor(kernel, options).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            store.awaitRegistration()

            coVerify(exactly = 1) { kernel.services.webhooks.addWebhooks(any(), any()) }
            val captures = kernel.services.captures
            coVerify(exactly = 0) { captures.saveCapture(any(), any()) }
            coVerify(exactly = 1) { kernel.services.eventSeeding.seedEvents(any(), any()) }
            assertTrue(store.automaticRegistrationCompleted.value)
        }
    }

    @Test
    fun `a transient seeding failure retries registration on the same connection`() = runTest {
        val kernel = Kernel()
        val options = ChronicleOptions.development().copy(artifacts = KnownClientArtifacts(RegistrationEvent::class, RegistrationSeeder::class))
        var requests = 0
        coEvery { kernel.services.eventSeeding.seedEvents(any(), any()) } coAnswers {
            if (++requests == 1) throw Status.UNAVAILABLE.asRuntimeException()
            Seeding.CommandResult.newBuilder().setIsAuthorized(true).build()
        }

        clientFor(kernel, options).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            store.awaitRegistration()
            assertFalse(store.automaticRegistrationCompleted.value)

            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(2, requests)
            assertTrue(store.automaticRegistrationCompleted.value)
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `a partial observer failure retries only when all failures are transient`(permanent: Boolean) = runTest {
        val kernel = Kernel()
        val starts = mutableListOf<String>()
        val options = ChronicleOptions.development().copy(
            artifacts = KnownClientArtifacts(RegistrationEvent::class, ReadyReactor::class, DelayedReactor::class),
            artifactActivator = { type ->
                starts += checkNotNull(type.simpleName)
                if (permanent && type == ReadyReactor::class) throw IllegalStateException("invalid observer")
                if (type == DelayedReactor::class && starts.count { it == "DelayedReactor" } == 1) {
                    throw IllegalStateException("cannot start yet", Status.UNAVAILABLE.asRuntimeException())
                }
                ArtifactActivator.activate(type)
            }
        )

        clientFor(kernel, options).use { client ->
            val store = client.getEventStore("orders")
            kernel.connect()
            runCurrent()
            store.awaitRegistration()
            assertFalse(store.automaticRegistrationCompleted.value)

            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(
                mapOf("ReadyReactor" to 1, "DelayedReactor" to (if (permanent) 1 else 2)),
                starts.groupingBy { it }.eachCount()
            )
            assertEquals(!permanent, store.automaticRegistrationCompleted.value)
        }
    }

    @Test
    fun `an observer that fails because of its own timeout does not stop the other observers`() = runTest {
        val kernel = Kernel()
        val starts = mutableListOf<String>()
        val options = ChronicleOptions.development().copy(
            artifacts = KnownClientArtifacts(RegistrationEvent::class, ReadyReactor::class, DelayedReactor::class),
            artifactActivator = { type ->
                starts += checkNotNull(type.simpleName)
                if (starts.size == 1) throw IllegalStateException("cannot start", CancellationException("timed out"))
                ArtifactActivator.activate(type)
            }
        )

        clientFor(kernel, options).use { client ->
            client.getEventStore("orders")
            kernel.connect()
            runCurrent()

            assertEquals(setOf("ReadyReactor", "DelayedReactor"), starts.toSet())
        }
    }

    private fun TestScope.clientFor(
        kernel: Kernel,
        options: ChronicleOptions = ChronicleOptions.development().copy(artifacts = KnownClientArtifacts(RegistrationEvent::class))
    ) = ChronicleClient(options, kernel.connection, backgroundScope)

    private class Kernel {
        val lifecycle = ConnectionLifecycle()
        val services = mockk<ChronicleServices>(relaxed = true)
        val connection = mockk<ChronicleConnection>(relaxUnitFun = true)

        init {
            every { connection.services } returns services
            every { connection.lifecycle } returns lifecycle
            every { services.kernelVersion } returns { null }
            coEvery { services.eventStores.ensureEventStore(any(), any()) } returns
                Eventstores.CommandResult.newBuilder().setIsAuthorized(true).build()
            coEvery { services.eventTypes.registerEventTypes(any(), any()) } returns registrationAccepted
            every { services.observeReactor(any()) } returns flow { throw CancellationException() }
        }

        fun connect(): String = lifecycle.connectionId.also(lifecycle::markConnected)
    }
}
