// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.readModels

import Cratis.Chronicle.Contracts.ReadModels.MaterializedReadModelsGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.ReadModelsGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.Readmodels
import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import io.cratis.chronicle.connection.SwappableChannel
import io.cratis.chronicle.eventSequences.EventSequence
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.events.EventType
import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.Context
import io.grpc.Deadline
import io.grpc.ManagedChannel
import io.grpc.Metadata
import io.grpc.Status
import io.grpc.StatusException
import io.grpc.kotlin.GrpcContextElement
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import java.util.concurrent.TimeUnit.MILLISECONDS

private data class RetryBook(val title: String)

@EventType
private data class RetryBookAdded(val title: String)

private val retryAfter = Metadata.Key.of("retry-after", Metadata.ASCII_STRING_MARSHALLER)
private fun trailers(seconds: String) = Metadata().apply { put(retryAfter, seconds) }

@OptIn(ExperimentalCoroutinesApi::class)
class ReadRetryTests {
    enum class Read { KEY, ALL, PAGE }

    private class Reads(
        deadline: Deadline? = null,
        channel: Channel = mockk(),
        private val onRead: suspend (Int) -> Unit
    ) {
        private val stub = mockk<ReadModelsGrpcKt.ReadModelsCoroutineStub>()
        private val materialized = mockk<MaterializedReadModelsGrpcKt.MaterializedReadModelsCoroutineStub>()
        private val service = ReadModelsService("store", "default", stub, materialized, mockk(), mockk())
        private val json = """{"title":"Book"}"""
        var attempts = 0
            private set

        init {
            val options = CallOptions.DEFAULT.withDeadline(deadline)
            every { stub.callOptions } returns options
            every { materialized.callOptions } returns options
            every { stub.channel } returns channel
            every { materialized.channel } returns channel
            coEvery { stub.getInstanceByKey(any(), any()) } coAnswers {
                onRead(++attempts)
                Readmodels.GetInstanceByKeyResponse.newBuilder().setReadModel(json).build()
            }
            coEvery { stub.getAllInstances(any(), any()) } coAnswers {
                onRead(++attempts)
                Readmodels.GetAllInstancesResponse.newBuilder().addInstances(json).build()
            }
            coEvery { materialized.getInstances(any(), any()) } coAnswers {
                onRead(++attempts)
                Readmodels.GetInstancesResponse.newBuilder().addInstances(json).build()
            }
        }

        suspend fun get(read: Read = Read.KEY): List<RetryBook> = when (read) {
            Read.KEY -> listOfNotNull(service.getInstanceByKey(RetryBook::class, "book-1"))
            Read.ALL -> service.getInstances(RetryBook::class)
            Read.PAGE -> service.materialized.getInstances(RetryBook::class, 0, 10)
        }
    }

    @ParameterizedTest
    @EnumSource(Read::class)
    fun `reads succeed on a later attempt after honoring the server delay`(read: Read) = runTest {
        val rpc = Reads { if (it == 1) throw Status.UNAVAILABLE.asException(trailers("2")) }

        assertEquals(listOf(RetryBook("Book")), rpc.get(read))
        assertEquals(2, rpc.attempts)
        assertTrue(currentTime in 2_000L..2_400L)
    }

    @Test
    fun `a server delay equal to the wait budget is honored in full`(): Unit = runTest {
        val rpc = Reads { if (it == 1) throw Status.UNAVAILABLE.asException(trailers("10")) }

        assertEquals(listOf(RetryBook("Book")), rpc.get())
        assertEquals(2, rpc.attempts)
        assertEquals(10_000L, currentTime)
    }

    @Test
    fun `without a trailer backoff grows by 50 percent and stops at the fifth failure`(): Unit = runTest {
        val failures = List(5) { Status.UNAVAILABLE.withDescription("Attempt ${it + 1}").asRuntimeException() }
        val times = mutableListOf<Long>()
        val rpc = Reads {
            times += currentTime
            throw failures[it - 1]
        }

        assertSame(failures.last(), runCatching { rpc.get() }.exceptionOrNull())
        assertEquals(5, rpc.attempts)
        val waits = times.zipWithNext { before, after -> after - before }
        val ranges = listOf(800L..1_200L, 1_200L..1_800L, 1_800L..2_700L, 2_700L..4_050L)
        waits.zip(ranges).forEach { (wait, range) -> assertTrue(wait in range, "$wait not in $range") }
    }

    @Test
    fun `cancelling a read in backoff ends it without another attempt`(): Unit = runTest {
        val rpc = Reads { throw Status.UNAVAILABLE.asException(trailers("4")) }
        val reading = async { rpc.get() }
        runCurrent()
        assertEquals(1, rpc.attempts)

        reading.cancel()
        assertInstanceOf(CancellationException::class.java, runCatching { reading.await() }.exceptionOrNull())
        advanceUntilIdle()
        assertEquals(1, rpc.attempts)
        assertEquals(0L, currentTime)
    }

    @Test
    fun `cancelling the gRPC context in backoff ends the read without another attempt`(): Unit = runTest {
        Context.ROOT.withCancellation().use { context ->
            val rpc = Reads { throw Status.UNAVAILABLE.asException(trailers("4")) }
            val reading = async(GrpcContextElement(context)) { runCatching { rpc.get() }.exceptionOrNull() }
            runCurrent()
            assertEquals(1, rpc.attempts)

            context.cancel(null)
            runCurrent()
            assertTrue(reading.isCompleted)
            val failure = assertInstanceOf(StatusException::class.java, reading.await())
            assertEquals(Status.Code.CANCELLED, failure.status.code)
            advanceUntilIdle()
            assertEquals(1, rpc.attempts)
            assertEquals(0L, currentTime)
        }
    }

    @Test
    fun `channel shutdown during backoff prevents the next read attempt`(): Unit = runTest {
        val channel = mockk<ManagedChannel>()
        every { channel.isShutdown } returns false
        val failure = Status.UNAVAILABLE.asException(trailers("4"))
        val rpc = Reads(channel = SwappableChannel(channel)) { throw failure }
        val reading = async { runCatching { rpc.get() }.exceptionOrNull() }
        runCurrent()
        assertEquals(1, rpc.attempts)

        every { channel.isShutdown } returns true
        advanceUntilIdle()
        assertSame(failure, reading.await())
        assertEquals(1, rpc.attempts)
    }

    @Test
    fun `the deadline includes time spent on the first attempt`(): Unit = runTest {
        val ticker = object : Deadline.Ticker() {
            override fun nanoTime(): Long = MILLISECONDS.toNanos(testScheduler.currentTime)
        }
        val failure = Status.UNAVAILABLE.asException(trailers("2"))
        val rpc = Reads(Deadline.after(3_000, MILLISECONDS, ticker)) {
            delay(1_000)
            throw failure
        }

        assertSame(failure, runCatching { rpc.get() }.exceptionOrNull())
        assertEquals(1, rpc.attempts)
        assertEquals(1_000L, currentTime)
    }

    @Test
    fun `the cumulative wait budget stops retries without limiting time spent in reads`(): Unit = runTest {
        val failures = List(3) { Status.UNAVAILABLE.withDescription("Attempt ${it + 1}").asException(trailers("4")) }
        val rpc = Reads {
            delay(11_000)
            throw failures[it - 1]
        }

        assertSame(failures.last(), runCatching { rpc.get() }.exceptionOrNull())
        assertEquals(3, rpc.attempts)
        assertTrue(currentTime in 41_000L..42_600L)
    }

    @Test
    fun `another status is returned after one attempt`(): Unit = runTest {
        val failure = Status.PERMISSION_DENIED.asException(trailers("2"))
        val rpc = Reads { throw failure }

        assertSame(failure, runCatching { rpc.get() }.exceptionOrNull())
        assertEquals(1, rpc.attempts)
        assertEquals(0L, currentTime)
    }

    @Test
    fun `an unavailable keyed read with a session is not repeated`(): Unit = runTest {
        val failure = Status.UNAVAILABLE.asException(trailers("2"))
        val stub = mockk<ReadModelsGrpcKt.ReadModelsCoroutineStub>()
        coEvery { stub.getInstanceByKey(any(), any()) } throws failure
        val request = Readmodels.GetInstanceByKeyRequest.newBuilder().setSessionId("session").build()

        assertSame(failure, runCatching { stub.getInstanceByKeyWithRetry(request) }.exceptionOrNull())
        coVerify(exactly = 1) { stub.getInstanceByKey(any(), any()) }
    }

    @Test
    fun `an unavailable append is not repeated`(): Unit = runTest {
        val failure = Status.UNAVAILABLE.asException(trailers("2"))
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } throws failure
        val sequence = EventSequence(EventSequenceId.eventLog, "store", "default", stub)

        assertSame(failure, runCatching { sequence.append("book-1", RetryBookAdded("Book")) }.exceptionOrNull())
        coVerify(exactly = 1) { stub.append(any(), any()) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-delay", "-1", "Infinity"])
    fun `an invalid server delay falls back to the initial backoff`(trailer: String) = runTest {
        val rpc = Reads { if (it == 1) throw Status.UNAVAILABLE.asRuntimeException(trailers(trailer)) }

        assertEquals(listOf(RetryBook("Book")), rpc.get())
        assertEquals(2, rpc.attempts)
        assertTrue(currentTime in 800L..1_200L)
    }
}
