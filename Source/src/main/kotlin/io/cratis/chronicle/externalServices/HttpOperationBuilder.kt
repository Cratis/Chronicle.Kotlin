// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.Externalservices

/**
 * Builds the [Externalservices.ExternalServiceOperation] of an HTTP operation.
 *
 * @param role The role of the operation.
 * @param method The HTTP method.
 * @param route The route relative to the base address of the service,, with `{key}`, or a placeholder such as `{group}` for a part of a composite key, where the key goes.
 */
class HttpOperationBuilder(
    private val role: Externalservices.ExternalServiceOperationRole,
    private val method: String,
    private val route: String
) : IHttpOperationBuilder {
    private val headers = mutableMapOf<String, String>()
    private var body = Externalservices.ExternalServiceOperationBody.ReadModel
    private val bodyMap = linkedMapOf<String, String>()
    private val bodyOmit = mutableListOf<String>()
    private val bodyValues = linkedMapOf<String, String>()
    private val headerSecrets = linkedMapOf<String, String>()
    private val bodySecrets = linkedMapOf<String, String>()
    private var idempotency = Externalservices.ExternalServiceOperationIdempotency.Unspecified
    private var responsePath = ""
    private val responseMatch = linkedMapOf<String, String>()

    override fun idempotent(): IHttpOperationBuilder {
        idempotency = Externalservices.ExternalServiceOperationIdempotency.Idempotent
        return this
    }

    override fun notIdempotent(): IHttpOperationBuilder {
        idempotency = Externalservices.ExternalServiceOperationIdempotency.NotIdempotent
        return this
    }

    override fun withHeader(key: String, value: String): IHttpOperationBuilder {
        headers[key] = value
        return this
    }

    override fun withoutBody(): IHttpOperationBuilder {
        body = Externalservices.ExternalServiceOperationBody.Empty
        return this
    }

    override fun withPatchBody(): IHttpOperationBuilder {
        body = Externalservices.ExternalServiceOperationBody.Patch
        return this
    }

    override fun withMergePatchBody(): IHttpOperationBuilder {
        body = Externalservices.ExternalServiceOperationBody.MergePatch
        return this
    }

    override fun renameProperty(serviceName: String, readModelProperty: String): IHttpOperationBuilder {
        bodyMap[serviceName] = readModelProperty
        return this
    }

    override fun omitProperty(readModelProperty: String): IHttpOperationBuilder {
        bodyOmit.add(readModelProperty)
        return this
    }

    override fun withValue(serviceName: String, value: String): IHttpOperationBuilder {
        bodyValues[serviceName] = value
        return this
    }

    override fun withSecretHeader(header: String, secretName: String): IHttpOperationBuilder {
        headerSecrets[header] = secretName
        return this
    }

    override fun withSecretValue(serviceName: String, secretName: String): IHttpOperationBuilder {
        bodySecrets[serviceName] = secretName
        return this
    }

    override fun selectFromResponse(path: String): IHttpOperationBuilder {
        responsePath = path
        return this
    }

    override fun matchResponse(responseProperty: String, valueOrPlaceholder: String): IHttpOperationBuilder {
        responseMatch[responseProperty] = valueOrPlaceholder
        return this
    }

    /** Builds the operation. */
    fun build(): Externalservices.ExternalServiceOperation =
        Externalservices.ExternalServiceOperation.newBuilder()
            .setRole(role)
            .setMethod(method)
            .setRoute(route)
            .putAllHeaders(headers)
            .setBody(body)
            .putAllBodyMap(bodyMap)
            .addAllBodyOmit(bodyOmit)
            .putAllBodyValues(bodyValues)
            .setResponsePath(responsePath)
            .putAllResponseMatch(responseMatch)
            .setIdempotency(idempotency)
            .putAllHeaderSecrets(headerSecrets)
            .putAllBodySecrets(bodySecrets)
            .build()
}
