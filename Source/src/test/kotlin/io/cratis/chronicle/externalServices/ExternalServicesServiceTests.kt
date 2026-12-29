// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.ExternalServicesGrpcKt
import Cratis.Chronicle.Contracts.ExternalServices.Externalservices
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** A service is registered before the read models stored in it, so the event store has to exist by then. */
class ExternalServicesServiceTests {
    @Test
    fun `the event store is ensured before the service is added`() = runBlocking {
        val order = mutableListOf<String>()
        val stub = mockk<ExternalServicesGrpcKt.ExternalServicesCoroutineStub>()
        coEvery { stub.addExternalServices(any(), any()) } coAnswers {
            order += "add"
            Externalservices.CommandResult.newBuilder().setIsAuthorized(true).build()
        }

        ExternalServicesService("store", stub) { order += "ensure" }.register("service") { it.http("http://localhost") }

        assertEquals(listOf("ensure", "add"), order)
    }
}
