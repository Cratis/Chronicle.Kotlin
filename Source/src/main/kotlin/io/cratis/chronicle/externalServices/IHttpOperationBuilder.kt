// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

/**
 * Defines a fluent builder for one operation of an HTTP external service.
 */
interface IHttpOperationBuilder {
    /**
     * Adds a header to send with the request of the operation.
     *
     * @param key The header key.
     * @param value The header value.
     */
    fun withHeader(key: String, value: String): IHttpOperationBuilder

    /**
     * Sends the request without a body, instead of the read model as JSON.
     */
    fun withoutBody(): IHttpOperationBuilder

    /**
     * Sends a JSON Patch (RFC 6902) of what differs between the state the service holds and the desired state, over
     * the top level properties, instead of the read model. Use it with a verb such as PATCH.
     */
    fun withPatchBody(): IHttpOperationBuilder

    /**
     * Sends a JSON Merge Patch (RFC 7386) of what differs between the state the service holds and the desired state.
     */
    fun withMergePatchBody(): IHttpOperationBuilder

    /**
     * Sends a read model property under another name in the request body.
     *
     * @param serviceName The property name the service expects.
     * @param readModelProperty The read model property to send.
     */
    fun renameProperty(serviceName: String, readModelProperty: String): IHttpOperationBuilder

    /**
     * Leaves a read model property out of the request body, such as one the service owns.
     *
     * @param readModelProperty The read model property to leave out.
     */
    fun omitProperty(readModelProperty: String): IHttpOperationBuilder

    /**
     * Adds a property with a fixed value to the request body.
     *
     * @param serviceName The property name the service expects.
     * @param value The value.
     */
    fun withValue(serviceName: String, value: String): IHttpOperationBuilder

    /**
     * Sends a header whose value is a stored secret, resolved by the kernel when the request is built, so the value is
     * neither in the registration nor in an event. Store it first with [io.cratis.chronicle.secrets.ISecrets.set];
     * registering a service that names a secret that is not stored is refused. The secret name may hold `{key}`, or a
     * placeholder for a part of a composite key, so every instance can use its own secret.
     *
     * @param header The header name.
     * @param secretName The name of the stored secret.
     */
    fun withSecretHeader(header: String, secretName: String): IHttpOperationBuilder =
        throw UnsupportedOperationException("This HTTP operation builder does not support stored secrets")

    /**
     * Adds a request body property whose value is a stored secret, resolved by the kernel when the request is built.
     * See [withSecretHeader].
     *
     * @param serviceName The property name the service expects.
     * @param secretName The name of the stored secret.
     */
    fun withSecretValue(serviceName: String, secretName: String): IHttpOperationBuilder =
        throw UnsupportedOperationException("This HTTP operation builder does not support stored secrets")

    /**
     * Says where in the response the instance is, or the list that holds it, as a dot separated path such as `items`.
     *
     * @param path The path.
     */
    fun selectFromResponse(path: String): IHttpOperationBuilder

    /**
     * Picks the instance out of a list in the response: the item whose property equals the value, which is text or a
     * placeholder such as `{member}` for a part of the key. When no item matches the instance is absent.
     *
     * @param responseProperty The property of the response items.
     * @param valueOrPlaceholder The value or placeholder to match.
     */
    fun matchResponse(responseProperty: String, valueOrPlaceholder: String): IHttpOperationBuilder

    /**
     * States that repeating the operation leaves the same result, overriding what its verb implies: a `POST` whose
     * service honors the `Idempotency-Key` header is idempotent. Only a write operation has idempotency.
     */
    fun idempotent(): IHttpOperationBuilder =
        throw UnsupportedOperationException("This HTTP operation builder does not support stating idempotency")

    /**
     * States that repeating the operation can change the result again, overriding what its verb implies: a `PUT`
     * that appends is not idempotent. A sink that uses it cannot be replayed.
     */
    fun notIdempotent(): IHttpOperationBuilder =
        throw UnsupportedOperationException("This HTTP operation builder does not support stating idempotency")
}
