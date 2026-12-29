// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.captures

/**
 * An event a capture appended, as read back from the event log.
 *
 * @property id The identity of the event within its capture, which is its sequence number.
 * @property content The JSON representation of the event.
 * @property eventTypeId The identifier of the event's type.
 * @property eventSourceId The event source the event was appended for.
 * @property sequenceNumber The position of the event in the event log.
 * @property occurred When the event was appended, as the ISO 8601 text the kernel returned.
 */
data class CapturedEvent(
    val id: String,
    val content: String,
    val eventTypeId: String,
    val eventSourceId: String,
    val sequenceNumber: Long,
    val occurred: String
)
