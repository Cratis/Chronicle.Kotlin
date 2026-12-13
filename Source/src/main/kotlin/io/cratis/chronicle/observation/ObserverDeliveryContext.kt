// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

/**
 * Describes one observer delivery to an [IObserverDeliveryScope].
 *
 * @param eventStore The name of the event store the events come from.
 * @param namespace The namespace the events come from, for example `acme~staging` in a rehearsal.
 * @param observerId The identifier of the reactor or reducer the events are delivered to.
 * @param kind Whether a reactor or a reducer handles them.
 * @param artifactType The class of the reactor or reducer.
 */
data class ObserverDeliveryContext(
    val eventStore: String,
    val namespace: String,
    val observerId: String,
    val kind: ObserverDeliveryKind,
    val artifactType: Class<*>
)
