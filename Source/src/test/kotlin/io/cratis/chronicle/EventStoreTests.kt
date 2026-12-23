// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import io.cratis.chronicle.artifacts.ArtifactActivator
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.connection.ChronicleConnectionFailed
import io.cratis.chronicle.connection.ChronicleServices
import io.cratis.chronicle.connection.ConnectionLifecycle
import io.cratis.chronicle.diagnostics.ChronicleTraces
import io.cratis.chronicle.projections.ProjectionsService
import io.cratis.chronicle.readModels.DefaultReadModelNamingPolicy
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.patterns.Patterns
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.java.BlockingEventStore
import io.cratis.chronicle.java.EventStoreJavaBridge
import io.grpc.Grpc
import io.grpc.InsecureChannelCredentials
import io.grpc.Status
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

@EventType
private data class AutoRegistrationEvent(val value: String)

@EventType
private data class ProductNoteUpdated(val note: String?)

@Reactor
private class AutoRegistrationReactor {
    fun on(event: AutoRegistrationEvent) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class EventStoreTests {

    // A channel is safe to construct without a live server - gRPC only dials on first RPC,
    // and none of the assertions below issue one.
    private fun newEventStore(): EventStore {
        val channel = Grpc.newChannelBuilderForAddress("localhost", 1, InsecureChannelCredentials.create()).build()
        return EventStore("my-store", "default", ChronicleServices(channel), ConnectionLifecycle())
    }

    @Test
    fun `stores graphs in Neo4j unless told otherwise`() {
        assertEquals("Neo4j", (newEventStore().projections as ProjectionsService).graphSinkTypeId)
    }

    @Test
    fun `gives the projections the graph sink it was configured with`() {
        val channel = Grpc.newChannelBuilderForAddress("localhost", 1, InsecureChannelCredentials.create()).build()
        val store = EventStore(
            "my-store",
            "default",
            ChronicleServices(channel),
            ConnectionLifecycle(),
            "MongoDB",
            KnownClientArtifacts.empty,
            ArtifactActivator,
            false,
            ChronicleTraces.default,
            DefaultReadModelNamingPolicy,
            "InMemoryGraph"
        )

        assertEquals("InMemoryGraph", (store.projections as ProjectionsService).graphSinkTypeId)
    }

    @Test
    fun `asks the kernel about behavior patterns`() {
        assertInstanceOf(Patterns::class.java, newEventStore().patterns)
    }

    @Test
    fun `getEventSequence returns an event sequence with the requested id`() {
        val store = newEventStore()
        val id = EventSequenceId("some-other-sequence")

        val sequence = store.getEventSequence(id)

        assertEquals(id, sequence.id)
    }

    @Test
    fun `getEventSequence returns the same cached instance for the same id`() {
        val store = newEventStore()
        val id = EventSequenceId("some-other-sequence")

        val first = store.getEventSequence(id)
        val second = store.getEventSequence(id)

        assertSame(first, second)
    }

    @Test
    fun `getEventSequence returns different instances for different ids`() {
        val store = newEventStore()

        val first = store.getEventSequence(EventSequenceId("sequence-one"))
        val second = store.getEventSequence(EventSequenceId("sequence-two"))

        assertNotSame(first, second)
    }

    @Test
    fun `a rejected connection fails a pending registration wait and the first append`() = runTest {
        val lifecycle = ConnectionLifecycle()
        val channel = Grpc.newChannelBuilderForAddress("localhost", 1, InsecureChannelCredentials.create()).build()
        val store = EventStore("my-store", "default", ChronicleServices(channel), lifecycle, autoDiscoverAndRegister = true)
        val waiter = async { runCatching { store.awaitRegistration() } }
        val append = async { runCatching { store.eventLog.append("order-1", Any()) } }
        runCurrent()
        assertFalse(waiter.isCompleted)
        assertFalse(append.isCompleted)

        val rejection = Status.UNAUTHENTICATED.asRuntimeException()
        lifecycle.markTerminalFailure(rejection)
        runCurrent()

        assertSame(rejection, assertInstanceOf(ChronicleConnectionFailed::class.java, waiter.await().exceptionOrNull()).cause)
        assertSame(rejection, assertInstanceOf(ChronicleConnectionFailed::class.java, append.await().exceptionOrNull()).cause)
        val later = runCatching { store.awaitRegistration() }
        assertInstanceOf(ChronicleConnectionFailed::class.java, later.exceptionOrNull())
        channel.shutdownNow()
    }

    @Test
    fun `a transient disconnect keeps registration waiting`() = runTest {
        val lifecycle = ConnectionLifecycle()
        val channel = Grpc.newChannelBuilderForAddress("localhost", 1, InsecureChannelCredentials.create()).build()
        val store = EventStore("my-store", "default", ChronicleServices(channel), lifecycle, autoDiscoverAndRegister = true)
        val waiter = async { runCatching { store.awaitRegistration() } }
        runCurrent()
        lifecycle.markDisconnected()
        runCurrent()
        assertFalse(waiter.isCompleted)

        lifecycle.markTerminalFailure(Status.PERMISSION_DENIED.asRuntimeException())
        runCurrent()
        assertInstanceOf(ChronicleConnectionFailed::class.java, waiter.await().exceptionOrNull())
        channel.shutdownNow()
    }

    @Test
    fun `Java blocking registration and append expose connection rejection`() {
        val lifecycle = ConnectionLifecycle()
        val channel = Grpc.newChannelBuilderForAddress("localhost", 1, InsecureChannelCredentials.create()).build()
        val store = EventStore("my-store", "default", ChronicleServices(channel), lifecycle, autoDiscoverAndRegister = true)
        val rejection = Status.UNAUTHENTICATED.asRuntimeException()
        lifecycle.markTerminalFailure(rejection)
        try {
            assertSame(rejection, assertThrows(ChronicleConnectionFailed::class.java) {
                BlockingEventStore(store).awaitRegistration()
            }.cause)
            assertSame(rejection, assertThrows(ChronicleConnectionFailed::class.java) {
                EventStoreJavaBridge.awaitRegistration(store)
            }.cause)
            assertSame(rejection, assertThrows(ChronicleConnectionFailed::class.java) {
                BlockingEventStore(store).eventLog.append("order-1", Any())
            }.cause)
        } finally {
            channel.shutdownNow()
        }
    }

    @Test
    fun `automatic registration logs failed observer once and retries on reconnect`() = runBlocking {
        val services = mockk<ChronicleServices>(relaxed = true)
        coEvery { services.eventStores.ensureEventStore(any(), any()) } returns mockk(relaxed = true)
        every { services.observeReactor(any()) } returns emptyFlow()
        val lifecycle = ConnectionLifecycle()
        val attempts = AtomicInteger()
        val output = ByteArrayOutputStream()
        val original = System.err
        try {
            System.setErr(PrintStream(output, true))
            val store = EventStore(
                "my-store", "default", services, lifecycle,
                artifacts = KnownClientArtifacts(AutoRegistrationReactor::class),
                artifactActivator = { type ->
                    if (attempts.getAndIncrement() == 0) throw IllegalStateException("cannot start")
                    ArtifactActivator.activate(type)
                },
                autoDiscoverAndRegister = true
            )
            lifecycle.markConnected(lifecycle.connectionId)
            withTimeout(2_000) {
                store.awaitRegistration()
                while (!output.toString().contains("AutoRegistrationReactor")) delay(10)
            }
            assertEquals(1, attempts.get())
            assertEquals(1, "AutoRegistrationReactor".toRegex().findAll(output.toString()).count())
            lifecycle.markDisconnected()
            lifecycle.markConnected(lifecycle.connectionId)
            withTimeout(2_000) { while (attempts.get() < 2) delay(10) }
            assertEquals(1, "AutoRegistrationReactor".toRegex().findAll(output.toString()).count())
        } finally {
            lifecycle.markDisconnected()
            System.setErr(original)
        }
    }

    @Test
    fun `an unreadable kernel version leaves out nullable markers and still starts reactors`() = runBlocking {
        val services = mockk<ChronicleServices>(relaxed = true)
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        every { services.kernelVersion } returns { throw IllegalStateException("version is not readable") }
        coEvery { services.eventStores.ensureEventStore(any(), any()) } returns mockk(relaxed = true)
        coEvery { services.eventTypes.registerEventTypes(capture(request), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()
        every { services.observeReactor(any()) } returns emptyFlow()
        val lifecycle = ConnectionLifecycle()
        val store = EventStore(
            "my-store", "default", services, lifecycle,
            artifacts = KnownClientArtifacts(ProductNoteUpdated::class, AutoRegistrationReactor::class),
            autoDiscoverAndRegister = true
        )
        try {
            lifecycle.markConnected(lifecycle.connectionId)
            withTimeout(10_000) { store.awaitRegistration() }
            assertEquals(
                """{"type":"object","properties":{"note":{"type":"string"}}}""",
                request.captured.typesList.single().schema
            )
            verify(timeout = 10_000) { services.observeReactor(any()) }
        } finally {
            lifecycle.markDisconnected()
        }
    }

    @Test
    fun `awaitRegistration returns straight away when automatic registration is turned off`() = runTest {
        // No kernel is reachable here, so a call that waited would never come back.
        withTimeout(1000) { newEventStore().awaitRegistration() }
    }
}
