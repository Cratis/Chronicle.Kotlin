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
     * Adds a property whose value the kernel reads from its own environment variable when the request is built, so a
     * secret is neither stored in the registration nor recorded in an event.
     *
     * @param serviceName The property name the service expects.
     * @param environmentVariable The environment variable of the Chronicle server.
     */
    fun withEnvironmentValue(serviceName: String, environmentVariable: String): IHttpOperationBuilder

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
