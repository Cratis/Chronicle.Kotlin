// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.ExternalServicesGrpcKt
import Cratis.Chronicle.Contracts.ExternalServices.Externalservices
import io.cratis.chronicle.refuseUnsuccessful

class ExternalServicesService(
    private val eventStoreName: String,
    private val stub: ExternalServicesGrpcKt.ExternalServicesCoroutineStub
) : IExternalServicesService {

    override suspend fun register(name: String, configure: (IExternalServiceBuilder) -> Unit) {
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
