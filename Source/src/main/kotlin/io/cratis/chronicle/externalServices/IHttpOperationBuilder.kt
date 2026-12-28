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
}
