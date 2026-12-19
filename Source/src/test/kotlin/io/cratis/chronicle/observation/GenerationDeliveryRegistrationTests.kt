// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import Cratis.Chronicle.Contracts.Observation.Reactors.ObservationReactors
import Cratis.Chronicle.Contracts.Observation.Reactors.ReactorsGrpcKt
import Cratis.Chronicle.Contracts.Observation.Reducers.ObservationReducers
import Cratis.Chronicle.Contracts.Observation.Reducers.ReducersGrpcKt
import io.cratis.chronicle.connection.ConnectionLifecycle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class GenerationDeliveryRegistrationTests {
    @ParameterizedTest
    @CsvSource("false, 0", "true, 1")
    fun `reactor registration sends the selected generation delivery`(pinned: Boolean, expected: Int) = runBlocking {
        val registered = CompletableDeferred<ObservationReactors.ReactorMessage>()
        val stub = mockk<ReactorsGrpcKt.ReactorsCoroutineStub>()
        every { stub.observe(any(), any()) } answers {
            captureRegistration(firstArg(), registered)
        }
        val reactor = if (pinned) JavaPinnedObservers.PinnedReactor() else JavaReactor()
        val job = ReactorsService("store", "default", connectedLifecycle(), stub, mockk()).register(reactor)
        try {
            val registration = withTimeout(2_000) { registered.await() }.content.value0.reactor
            assertEquals(expected, registration.generationDeliveryValue)
        } finally {
            job.cancelAndJoin()
        }
    }

    @ParameterizedTest
    @CsvSource("false, 0", "true, 1")
    fun `reducer registration sends the selected generation delivery`(pinned: Boolean, expected: Int) = runBlocking {
        val registered = CompletableDeferred<ObservationReducers.ReducerMessage>()
        val stub = mockk<ReducersGrpcKt.ReducersCoroutineStub>()
        every { stub.observe(any(), any()) } answers {
            captureRegistration(firstArg(), registered)
        }
        val reducer = if (pinned) JavaPinnedObservers.PinnedReducer() else JavaDefaultReducer()
        val job = ReducersService("store", "default", connectedLifecycle(), stub).register(reducer)
        try {
            val registration = withTimeout(2_000) { registered.await() }.content.value0.reducer
            assertEquals(expected, registration.generationDeliveryValue)
        } finally {
            job.cancelAndJoin()
        }
    }

    private fun connectedLifecycle() = ConnectionLifecycle().apply { markConnected(connectionId) }

    private fun <Request, Response> captureRegistration(
        requests: Flow<Request>,
        registered: CompletableDeferred<Request>
    ): Flow<Response> = flow { registered.complete(requests.first()) }
}
