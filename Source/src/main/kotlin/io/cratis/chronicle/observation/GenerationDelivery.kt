// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

/**
 * Sets how the kernel chooses the delivered generation for a [Reactor] or [Reducer].
 * An unannotated observer uses [EventGenerationDelivery.Compatibility]. Choose
 * [EventGenerationDelivery.Pinned] for handlers that still expect an older event shape.
 *
 * @property value The observer's delivery mode.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class GenerationDelivery(val value: EventGenerationDelivery)
