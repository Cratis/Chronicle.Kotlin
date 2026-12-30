// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.sinks

/**
 * Stores a read model, projected or reduced, in an external HTTP or gRPC service instead of in Chronicle.
 * The external service is the storage: nothing is materialized in Chronicle, and the read model is in the shape
 * the service expects.
 *
 * The service and its named operations are registered with
 * [io.cratis.chronicle.externalServices.IExternalServicesService]. The service must allow writes, and a read
 * operation is required because the previous state is read back from the service. A [io.cratis.chronicle.readModels.Passive]
 * read model has no observer writing it, so the annotation does not apply to it.
 *
 * @property service The name of the registered external service.
 * @property upsert The name of the operation that creates or replaces an instance.
 * @property read The name of the operation that reads an instance back.
 * @property remove The name of the operation that removes an instance. Without it, removals are refused.
 * @property replay Whether the state can be replayed. When it cannot, the observer is not replayable. A policy only
 * narrows what the write operations allow: not stated, it is derived from them, so the state can be replayed only when
 * every write operation the sink uses is idempotent.
 * @property then Further services the same state is written to, in order after the first. A removal goes the other
 * way, the last service first, so a resource that depends on another is removed before the one it depends on.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class ExternalServiceSink(
    val service: String,
    val upsert: String,
    val read: String,
    val remove: String = "",
    val replay: ExternalServiceReplay = ExternalServiceReplay.Derived,
    val then: Array<ExternalServiceSinkThen> = []
)

/**
 * A further external service a read model is written to, after the one named by [ExternalServiceSink]. Every service
 * needs a read operation and a service can be named only once.
 *
 * @property service The name of the registered external service.
 * @property upsert The name of the operation that creates or replaces an instance.
 * @property read The name of the operation that reads an instance back.
 * @property remove The name of the operation that removes an instance. Without it, removals are refused.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class ExternalServiceSinkThen(
    val service: String,
    val upsert: String,
    val read: String,
    val remove: String = ""
)
