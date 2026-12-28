// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.Externalservices

/**
 * Builds the [Externalservices.ExternalServiceOperation] of an HTTP operation.
 *
 * @param role The role of the operation.
 * @param method The HTTP method.
 * @param route The route relative to the base address of the service, with `{key}` where the key goes.
 */
class HttpOperationBuilder(
    private val role: Externalservices.ExternalServiceOperationRole,
    private val method: String,
    private val route: String
) : IHttpOperationBuilder {
    private val headers = mutableMapOf<String, String>()
    private var withoutBody = false

    override fun withHeader(key: String, value: String): IHttpOperationBuilder {
        headers[key] = value
        return this
    }

    override fun withoutBody(): IHttpOperationBuilder {
        withoutBody = true
        return this
    }

    /** Builds the operation. */
    fun build(): Externalservices.ExternalServiceOperation =
        Externalservices.ExternalServiceOperation.newBuilder()
            .setRole(role)
            .setMethod(method)
            .setRoute(route)
            .putAllHeaders(headers)
            .setBody(
                if (withoutBody) Externalservices.ExternalServiceOperationBody.Empty
                else Externalservices.ExternalServiceOperationBody.ReadModel
            )
            .build()
}
