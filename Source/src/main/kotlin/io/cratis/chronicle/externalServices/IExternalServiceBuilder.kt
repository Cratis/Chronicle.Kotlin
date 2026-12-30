// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

/**
 * Defines a fluent builder for configuring an external service.
 */
interface IExternalServiceBuilder {
    /**
     * Configures the service as an HTTP endpoint.
     *
     * @param url The base URL of the endpoint.
     */
    fun http(url: String): IExternalServiceBuilder

    /**
     * Configures the service as a gRPC endpoint a capture can call a method on. By default the kernel reads the
     * method's types from the server's gRPC reflection, so the server must have it enabled; a server without it is
     * described by [withGrpcDescriptorSet]. Authorization and headers apply as for an HTTP endpoint, the headers being
     * sent as call metadata. A capture on it names the method to call as its route, `package.Service/Method`. Needs a
     * kernel with gRPC external services.
     *
     * @param url The base URL of the gRPC server, for example `https://spectrum.example.com`.
     */
    fun grpc(url: String): IExternalServiceBuilder

    /**
     * Describes the messages of a gRPC endpoint with a protobuf descriptor set, so the kernel never asks the server for
     * them and the server needs no gRPC reflection.
     *
     * It is a snapshot of the `.proto` the client has: what is registered is what the kernel reads with, so register
     * again when the service changes (a client does on every connection). Building fails for an endpoint that is not
     * gRPC. Needs Chronicle 19.273.
     *
     * @param descriptorSet A serialized `google.protobuf.FileDescriptorSet` of the service and every file it imports,
     * as `protoc --descriptor_set_out=spectrum.desc --include_imports spectrum.proto` writes it. It cannot be empty.
     */
    fun withGrpcDescriptorSet(descriptorSet: ByteArray): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support gRPC descriptor sets")

    /**
     * Describes the messages of a gRPC endpoint with a descriptor set read from a file, now, so a missing file fails
     * here and not when the service is registered. See [withGrpcDescriptorSet].
     *
     * @param path The path of the descriptor set file.
     */
    fun withGrpcDescriptorSetFile(path: java.nio.file.Path): IExternalServiceBuilder =
        withGrpcDescriptorSet(java.nio.file.Files.readAllBytes(path))

    /**
     * Has the kernel ask the gRPC server for its messages through server reflection. That is the default; this undoes
     * [withGrpcDescriptorSet].
     */
    fun withGrpcReflection(): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support choosing how a gRPC endpoint is described")

    /**
     * Configures basic authentication for an HTTP endpoint.
     *
     * @param username The username.
     * @param password The password.
     */
    fun withBasicAuth(username: String, password: String): IExternalServiceBuilder

    /**
     * Configures bearer token authentication for an HTTP endpoint.
     *
     * @param token The bearer token.
     */
    fun withBearerToken(token: String): IExternalServiceBuilder

    /**
     * Configures OAuth authentication for an HTTP endpoint.
     *
     * @param authority The OAuth authority.
     * @param clientId The OAuth client id.
     * @param clientSecret The OAuth client secret.
     */
    fun withOAuth(authority: String, clientId: String, clientSecret: String): IExternalServiceBuilder

    /**
     * Configures OAuth client-credentials authentication for an HTTP endpoint and requests a scope with the token.
     *
     * The kernel sends the scope in its client-credentials token request. An empty scope requests no
     * scope, the same as the three-argument overload.
     *
     * @param authority The OAuth authority.
     * @param clientId The OAuth client id.
     * @param clientSecret The OAuth client secret.
     * @param scope The space-separated scope to request, for example `api.read api.write`.
     */
    fun withOAuth(authority: String, clientId: String, clientSecret: String, scope: String): IExternalServiceBuilder =
        if (scope.isEmpty()) {
            withOAuth(authority, clientId, clientSecret)
        } else {
            throw UnsupportedOperationException("This external service builder does not support an OAuth scope")
        }

    /**
     * Configures managed identity authorization for an HTTP endpoint: the kernel acquires the token with its own
     * identity, for the scope, so no credential is registered. It works only for an identity, scope and host the
     * operator approved in the kernel's `ExternalServices:ManagedIdentity` configuration.
     *
     * @param scope The scope the token is requested for, for example `api://<application-id>/.default`.
     * @param clientId The client id of a user-assigned managed identity. Leave empty for the system-assigned identity.
     */
    fun withManagedIdentity(scope: String, clientId: String = ""): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support managed identity")

    /**
     * Adds a header to send with every HTTP request.
     *
     * @param key The header key.
     * @param value The header value.
     */
    fun withHeader(key: String, value: String): IExternalServiceBuilder

    /**
     * Configures the service as a Microsoft SQL Server database endpoint.
     *
     * @param host The database host.
     * @param database The database name.
     * @param username The username used to connect.
     * @param password The password used to connect.
     * @param port The database port. Leave as 0 to use the provider default.
     */
    fun msSql(host: String, database: String, username: String, password: String, port: Int = 0): IExternalServiceBuilder

    /**
     * Configures the service as a PostgreSQL database endpoint.
     *
     * @param host The database host.
     * @param database The database name.
     * @param username The username used to connect.
     * @param password The password used to connect.
     * @param port The database port. Leave as 0 to use the provider default.
     */
    fun postgreSql(host: String, database: String, username: String, password: String, port: Int = 0): IExternalServiceBuilder

    /**
     * Adds a provider-specific option to a database endpoint's connection string.
     *
     * @param key The option key.
     * @param value The option value.
     */
    fun withOption(key: String, value: String): IExternalServiceBuilder

    /**
     * Allows Chronicle to write to the service. Without it, the service can only be read, by captures. A read model
     * stored in the service with [io.cratis.chronicle.sinks.ExternalServiceSink] needs it.
     */
    fun allowWrites(): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support writes")

    /**
     * Declares the HTTP operation that creates or replaces an instance. For an HTTP service only.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The HTTP method: GET, PUT, POST, PATCH or DELETE.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Configures the headers and body of the operation, and optionally states its idempotency; what is
     * not stated follows the verb: GET, PUT, DELETE, HEAD and OPTIONS are idempotent, POST and PATCH are not.
     */
    fun httpUpsert(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")

    /**
     * Declares the HTTP operation that removes an instance. For an HTTP service only. Without one, removals are refused.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The HTTP method.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Configures the headers and body of the operation.
     */
    fun httpRemove(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")

    /**
     * Declares the HTTP operation that reads an instance back. For an HTTP service only. A sink needs one.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The HTTP method.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Configures the headers and body of the operation.
     */
    fun httpRead(name: String, method: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")

    /**
     * Declares an HTTP operation that creates or replaces an instance with a PUT, which is idempotent unless [IHttpOperationBuilder.notIdempotent] says otherwise.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation, such as [IHttpOperationBuilder.notIdempotent].
     */
    fun httpPutUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpUpsert(name, "PUT", route, configure)

    /**
     * Declares an HTTP operation that creates or replaces an instance with a POST, which is not idempotent unless [IHttpOperationBuilder.idempotent] says the service honors the idempotency key.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation, such as [IHttpOperationBuilder.idempotent].
     */
    fun httpPostUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpUpsert(name, "POST", route, configure)

    /**
     * Declares an HTTP operation that creates or changes an instance with a PATCH, which is not idempotent unless [IHttpOperationBuilder.idempotent] says so.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation, such as [IHttpOperationBuilder.idempotent].
     */
    fun httpPatchUpsert(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpUpsert(name, "PATCH", route, configure)

    /**
     * Declares an HTTP operation that removes an instance with a DELETE, which is idempotent unless [IHttpOperationBuilder.notIdempotent] says otherwise.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation.
     */
    fun httpDeleteRemove(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpRemove(name, "DELETE", route, configure)

    /**
     * Declares an HTTP operation that removes an instance with a POST, which is not idempotent unless [IHttpOperationBuilder.idempotent] says so.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation.
     */
    fun httpPostRemove(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpRemove(name, "POST", route, configure)

    /**
     * Declares an HTTP operation that reads an instance back with a GET. A read is always safe to repeat.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation.
     */
    fun httpGetRead(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpRead(name, "GET", route, configure)

    /**
     * Declares an HTTP operation that reads an instance back with a POST. A read is always safe to repeat.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param route The route relative to the base URL, with `{key}` where the key of the instance goes.
     * @param configure Optional details of the operation.
     */
    fun httpPostRead(name: String, route: String, configure: (IHttpOperationBuilder) -> Unit = {}): IExternalServiceBuilder =
        httpRead(name, "POST", route, configure)

    /**
     * Declares the unary gRPC method that creates or replaces an instance, stating whether repeating it is safe. There
     * is no default for a gRPC write: a method has no verb to say it.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The method, `package.Service/Method`.
     * @param keyField The field of the request the key of the instance goes in.
     * @param idempotency Whether repeating the call leaves the same result; a replay can only go through idempotent writes.
     * @param bodyField The field of the request the read model goes in. Empty when the read model is the request message.
     */
    fun grpcUpsert(name: String, method: String, keyField: String, idempotency: ExternalServiceIdempotency, bodyField: String = ""): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support stating the idempotency of a gRPC operation")

    /**
     * Declares the unary gRPC method that removes an instance, stating whether repeating it is safe. Without one,
     * removals are refused.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The method, `package.Service/Method`.
     * @param keyField The field of the request the key of the instance goes in.
     * @param idempotency Whether repeating the call leaves the same result; a replay can only go through idempotent writes.
     */
    fun grpcRemove(name: String, method: String, keyField: String, idempotency: ExternalServiceIdempotency): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support stating the idempotency of a gRPC operation")

    /**
     * Declares the unary gRPC method that creates or replaces an instance. For a gRPC service only.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The method, `package.Service/Method`.
     * @param keyField The field of the request the key of the instance goes in.
     * @param bodyField The field of the request the read model goes in. Empty when the read model is the request message.
     */
    @Deprecated(
        "A gRPC write is treated as not idempotent unless stated, so a sink that uses it cannot be replayed. State it.",
        ReplaceWith("grpcUpsert(name, method, keyField, ExternalServiceIdempotency.Idempotent, bodyField)")
    )
    fun grpcUpsert(name: String, method: String, keyField: String, bodyField: String = ""): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")

    /**
     * Declares the unary gRPC method that removes an instance. For a gRPC service only. Without one, removals are refused.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The method, `package.Service/Method`.
     * @param keyField The field of the request the key of the instance goes in.
     */
    @Deprecated(
        "A gRPC write is treated as not idempotent unless stated, so a sink that uses it cannot be replayed. State it.",
        ReplaceWith("grpcRemove(name, method, keyField, ExternalServiceIdempotency.Idempotent)")
    )
    fun grpcRemove(name: String, method: String, keyField: String): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")

    /**
     * Declares the unary gRPC method that reads an instance back. For a gRPC service only. A sink needs one.
     *
     * @param name The name of the operation, which a sink refers to.
     * @param method The method, `package.Service/Method`.
     * @param keyField The field of the request the key of the instance goes in.
     */
    fun grpcRead(name: String, method: String, keyField: String): IExternalServiceBuilder =
        throw UnsupportedOperationException("This external service builder does not support operations")
}
