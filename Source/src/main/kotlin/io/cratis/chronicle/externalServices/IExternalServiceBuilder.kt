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
     * gRPC. Needs Chronicle 19.271.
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
}
