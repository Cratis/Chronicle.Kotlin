// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

/** Selects how Chronicle chooses the generation of each delivered event for a reactor or reducer. */
enum class EventGenerationDelivery(internal val wireValue: Int) {
    /** Keeps Chronicle's default generation selection. */
    Compatibility(0),

    /** Delivers events in the generation declared by the observer's handler for each event type. */
    Pinned(1)
}
