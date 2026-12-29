// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.ExternalServicesGrpcKt
import Cratis.Chronicle.Contracts.ExternalServices.Externalservices
import io.cratis.chronicle.refuseUnsuccessful

/**
 * @param eventStoreName The event store the services belong to.
 * @param stub The kernel's external services service.
 * @param ensureEventStore Makes sure the event store exists before a service is added to it. A service is registered
 *   before the read models stored in it, so on a client that has not registered its artifacts yet the store may not
 *   exist; the kernel refuses a service for a store it does not know.
 */
class ExternalServicesService(
    private val eventStoreName: String,
    private val stub: ExternalServicesGrpcKt.ExternalServicesCoroutineStub,
    private val ensureEventStore: suspend () -> Unit = {}
) : IExternalServicesService {

    override suspend fun register(name: String, configure: (IExternalServiceBuilder) -> Unit) {
        ensureEventStore()
        val builder = ExternalServiceBuilder()
        configure(builder)
        val definition = builder.build(name, name)

        val request = Externalservices.AddExternalServicesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .addExternalServices(definition)
            .build()

        val result = stub.addExternalServices(request)
        refuseUnsuccessful(
            "add external services",
            result.isAuthorized,
            result.authorizationFailureReason,
            result.exceptionMessagesList,
            result.validationResultsList.map { it.message }
        )
    }
}
