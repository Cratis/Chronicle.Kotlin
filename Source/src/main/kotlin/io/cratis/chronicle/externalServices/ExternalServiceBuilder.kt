// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.Externalservices

class ExternalServiceBuilder : IExternalServiceBuilder {
    private val headers = mutableMapOf<String, String>()
    private val options = mutableMapOf<String, String>()
    private var type: Externalservices.ExternalServiceEndpointType = Externalservices.ExternalServiceEndpointType.Http
    private var url: String = ""
    private var authorization: Authorization? = null
    private var host: String = ""
    private var port: Int = 0
    private var database: String = ""
    private var username: String = ""
    private var password: String = ""
    private var isGrpc = false
    private var grpcDescriptorSet: ByteArray? = null
    private var allowWrites = false
    private val operations = linkedMapOf<String, Externalservices.ExternalServiceOperation>()
    private val httpOperations = linkedSetOf<String>()
    private val grpcOperations = linkedSetOf<String>()

    override fun http(url: String): IExternalServiceBuilder {
        type = Externalservices.ExternalServiceEndpointType.Http
        isGrpc = false
        this.url = url
        return this
    }

    override fun grpc(url: String): IExternalServiceBuilder {
        type = Externalservices.ExternalServiceEndpointType.Http
        isGrpc = true
        this.url = url
        return this
    }

    override fun withGrpcDescriptorSet(descriptorSet: ByteArray): IExternalServiceBuilder {
        require(descriptorSet.isNotEmpty()) { "A gRPC descriptor set cannot be empty" }
        grpcDescriptorSet = descriptorSet.copyOf()
        return this
    }

    override fun withGrpcReflection(): IExternalServiceBuilder {
        grpcDescriptorSet = null
        return this
    }

    override fun allowWrites(): IExternalServiceBuilder {
        allowWrites = true
        return this
    }

    override fun httpUpsert(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        addHttp(name, Externalservices.ExternalServiceOperationRole.Upsert, method, route, configure)

    override fun httpRemove(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        addHttp(name, Externalservices.ExternalServiceOperationRole.Remove, method, route, configure)

    override fun httpRead(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        addHttp(name, Externalservices.ExternalServiceOperationRole.Read, method, route, configure)

    override fun httpPutUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpUpsert(name, "PUT", route, configure)

    override fun httpPostUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpUpsert(name, "POST", route, configure)

    override fun httpPatchUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpUpsert(name, "PATCH", route, configure)

    override fun httpDeleteRemove(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpRemove(name, "DELETE", route, configure)

    override fun httpPostRemove(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpRemove(name, "POST", route, configure)

    override fun httpGetRead(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpRead(name, "GET", route, configure)

    override fun httpPostRead(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit) =
        httpRead(name, "POST", route, configure)

    override fun grpcUpsert(name: String, method: String, keyField: String, idempotency: ExternalServiceIdempotency, bodyField: String) =
        addGrpc(name, Externalservices.ExternalServiceOperationRole.Upsert, method, keyField, bodyField, idempotency)

    override fun grpcRemove(name: String, method: String, keyField: String, idempotency: ExternalServiceIdempotency) =
        addGrpc(name, Externalservices.ExternalServiceOperationRole.Remove, method, keyField, "", idempotency)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun grpcUpsert(name: String, method: String, keyField: String, bodyField: String) =
        addGrpc(name, Externalservices.ExternalServiceOperationRole.Upsert, method, keyField, bodyField, null)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun grpcRemove(name: String, method: String, keyField: String) =
        addGrpc(name, Externalservices.ExternalServiceOperationRole.Remove, method, keyField, "", null)

    override fun grpcRead(name: String, method: String, keyField: String) =
        addGrpc(name, Externalservices.ExternalServiceOperationRole.Read, method, keyField, "", null)

    override fun withBasicAuth(username: String, password: String): IExternalServiceBuilder {
        authorization = Authorization.Basic(username, password)
        return this
    }

    override fun withBearerToken(token: String): IExternalServiceBuilder {
        authorization = Authorization.Bearer(token)
        return this
    }

    override fun withOAuth(authority: String, clientId: String, clientSecret: String): IExternalServiceBuilder =
        withOAuth(authority, clientId, clientSecret, scope = "")

    override fun withOAuth(authority: String, clientId: String, clientSecret: String, scope: String): IExternalServiceBuilder {
        authorization = Authorization.OAuth(authority, clientId, clientSecret, scope)
        return this
    }

    override fun withManagedIdentity(scope: String, clientId: String): IExternalServiceBuilder {
        require(scope.isNotBlank()) { "A managed identity needs the scope the token is requested for" }
        authorization = Authorization.ManagedIdentity(clientId, scope)
        return this
    }

    override fun withHeader(key: String, value: String): IExternalServiceBuilder {
        headers[key] = value
        return this
    }

    override fun msSql(host: String, database: String, username: String, password: String, port: Int): IExternalServiceBuilder =
        configureDatabase(Externalservices.ExternalServiceEndpointType.MsSql, host, database, username, password, port)

    override fun postgreSql(host: String, database: String, username: String, password: String, port: Int): IExternalServiceBuilder =
        configureDatabase(Externalservices.ExternalServiceEndpointType.PostgreSql, host, database, username, password, port)

    override fun withOption(key: String, value: String): IExternalServiceBuilder {
        options[key] = value
        return this
    }

    /**
     * Builds the [Externalservices.ExternalServiceDefinition].
     *
     * @param id The identifier of the external service.
     * @param name The human-readable name of the external service.
     */
    fun build(id: String, name: String): Externalservices.ExternalServiceDefinition {
        check(grpcDescriptorSet == null || isGrpc) {
            "The external service '$name' has a gRPC descriptor set, but it is not a gRPC endpoint"
        }

        validateOperations(name)

        val endpointBuilder = Externalservices.ExternalServiceEndpoint.newBuilder()
        // A gRPC endpoint is configured like an HTTP one, so it keeps the HTTP configuration and only the type differs.
        endpointBuilder.setType(if (isGrpc) Externalservices.ExternalServiceEndpointType.Grpc else type)

        if (type == Externalservices.ExternalServiceEndpointType.Http) {
            val httpBuilder = Externalservices.HttpEndpointConfiguration.newBuilder()
                .setUrl(url)
                .putAllHeaders(headers)

            authorization?.let { auth ->
                val oneOfBuilder = Externalservices.OneOf_BasicAuthorization_BearerTokenAuthorization_OAuthAuthorization.newBuilder()
                when (auth) {
                    is Authorization.Basic -> oneOfBuilder.setValue0(
                        Externalservices.BasicAuthorization.newBuilder()
                            .setUsername(auth.username)
                            .setPassword(auth.password)
                            .build()
                    )
                    is Authorization.Bearer -> oneOfBuilder.setValue1(
                        Externalservices.BearerTokenAuthorization.newBuilder()
                            .setToken(auth.token)
                            .build()
                    )
                    // Carried beside the oneOf, in its own field, handled below.
                    is Authorization.ManagedIdentity -> oneOfBuilder
                    is Authorization.OAuth -> oneOfBuilder.setValue2(
                        Externalservices.OAuthAuthorization.newBuilder()
                            .setAuthority(auth.authority)
                            .setClientId(auth.clientId)
                            .setClientSecret(auth.clientSecret)
                            .setScope(auth.scope)
                            .build()
                    )
                }
                if (auth is Authorization.ManagedIdentity) {
                    httpBuilder.setManagedIdentity(
                        Externalservices.ManagedIdentityAuthorization.newBuilder()
                            .setClientId(auth.clientId)
                            .setScope(auth.scope)
                            .build()
                    )
                } else {
                    httpBuilder.setAuthorization(oneOfBuilder.build())
                }
            }

            endpointBuilder.setHttp(httpBuilder.build())

            grpcDescriptorSet?.let { descriptorSet ->
                endpointBuilder.setSchema(
                    Externalservices.GrpcSchema.newBuilder()
                        .setSource(Externalservices.GrpcSchemaSource.Descriptor)
                        .setFileDescriptorSet(com.google.protobuf.ByteString.copyFrom(descriptorSet))
                        .build()
                )
            }
        } else {
            endpointBuilder.setDatabase(
                Externalservices.DatabaseEndpointConfiguration.newBuilder()
                    .setHost(host)
                    .setPort(port)
                    .setDatabase(database)
                    .setUsername(username)
                    .setPassword(password)
                    .putAllOptions(options)
                    .build()
            )
        }

        if (allowWrites || operations.isNotEmpty()) {
            endpointBuilder.setWrites(
                Externalservices.ExternalServiceWrites.newBuilder()
                    .setAllowWrites(allowWrites)
                    .putAllOperations(operations)
                    .build()
            )
        }

        return Externalservices.ExternalServiceDefinition.newBuilder()
            .setId(id)
            .setName(name)
            .setEndpoint(endpointBuilder.build())
            .build()
    }

    private fun addHttp(
        name: String,
        role: Externalservices.ExternalServiceOperationRole,
        method: String,
        route: String,
        configure: (IHttpOperationBuilder) -> Unit
    ): IExternalServiceBuilder {
        require(name.isNotBlank()) { "An operation needs a name" }
        require(method.isNotBlank()) { "The operation '$name' needs an HTTP method" }
        require(route.isNotBlank()) { "The operation '$name' needs a route" }
        val builder = HttpOperationBuilder(role, method.trim().uppercase(), route)
        configure(builder)
        operations[name] = builder.build()
        httpOperations.add(name)
        grpcOperations.remove(name)
        return this
    }

    private fun addGrpc(
        name: String,
        role: Externalservices.ExternalServiceOperationRole,
        method: String,
        keyField: String,
        bodyField: String,
        idempotency: ExternalServiceIdempotency?
    ): IExternalServiceBuilder {
        require(name.isNotBlank()) { "An operation needs a name" }
        require(method.isNotBlank()) { "The operation '$name' needs a method" }
        require(keyField.isNotBlank()) { "The operation '$name' needs the request field the key of the instance goes in" }
        operations[name] = Externalservices.ExternalServiceOperation.newBuilder()
            .setRole(role)
            .setMethod(method)
            .setKeyField(keyField)
            .setBodyField(bodyField)
            .setIdempotency(
                when (idempotency) {
                    ExternalServiceIdempotency.Idempotent -> Externalservices.ExternalServiceOperationIdempotency.Idempotent
                    ExternalServiceIdempotency.NotIdempotent -> Externalservices.ExternalServiceOperationIdempotency.NotIdempotent
                    null -> Externalservices.ExternalServiceOperationIdempotency.Unspecified
                }
            )
            .build()
        grpcOperations.add(name)
        httpOperations.remove(name)
        return this
    }

    private fun validateOperations(serviceName: String) {
        check(httpOperations.isEmpty() || (type == Externalservices.ExternalServiceEndpointType.Http && !isGrpc)) {
            "The external service '$serviceName' declares HTTP operations (${httpOperations.joinToString()}), but it is not an HTTP endpoint"
        }
        check(grpcOperations.isEmpty() || isGrpc) {
            "The external service '$serviceName' declares gRPC operations (${grpcOperations.joinToString()}), but it is not a gRPC endpoint"
        }
        httpOperations.firstOrNull { !routePlaceholder.containsMatchIn(operations.getValue(it).route) }?.let {
            error("The route of operation '$it' of the external service '$serviceName' must contain '{key}', or a placeholder such as '{group}' for a part of the key, where the instance goes")
        }
        grpcOperations.firstOrNull { !isServiceMethod(operations.getValue(it).method) }?.let {
            error("The method of operation '$it' of the external service '$serviceName' must be 'package.Service/Method'")
        }
    }

    private fun isServiceMethod(method: String): Boolean {
        val slash = method.indexOf('/')
        return slash > 0 && slash < method.length - 1 && method.indexOf('/', slash + 1) < 0
    }

    private fun configureDatabase(
        type: Externalservices.ExternalServiceEndpointType,
        host: String,
        database: String,
        username: String,
        password: String,
        port: Int
    ): IExternalServiceBuilder {
        this.type = type
        this.isGrpc = false
        this.host = host
        this.database = database
        this.username = username
        this.password = password
        this.port = port
        return this
    }

    private sealed class Authorization {
        // Final here, so the data classes below do not generate a toString that prints credentials.
        final override fun toString(): String = "${this::class.simpleName}(redacted)"

        data class ManagedIdentity(val clientId: String, val scope: String) : Authorization()
        data class Basic(val username: String, val password: String) : Authorization()
        data class Bearer(val token: String) : Authorization()
        data class OAuth(
            val authority: String,
            val clientId: String,
            val clientSecret: String,
            val scope: String,
        ) : Authorization()
    }
}

private val routePlaceholder = Regex("""\{[A-Za-z_][A-Za-z0-9_.\-]*\}""")
