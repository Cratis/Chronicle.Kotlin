// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

/** What kind of observer an [ObserverDeliveryContext] describes a delivery to. */
enum class ObserverDeliveryKind {
    /** A reactor handler or batch method. */
    REACTOR,

    /** A reducer folding an event source. */
    REDUCER
}
