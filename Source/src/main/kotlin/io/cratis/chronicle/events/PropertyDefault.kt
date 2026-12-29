// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

/**
 * Proposes a default when this property is added to an already registered event generation.
 * The kernel records the default for that generation; it is not used on first registration.
 *
 * @property value The JSON text to send to the kernel, for example `"12.5"` for a number or
 * `"\"NOK\""` for text. Use a nullable property instead of declaring JSON `null`.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class PropertyDefault(val value: String)
