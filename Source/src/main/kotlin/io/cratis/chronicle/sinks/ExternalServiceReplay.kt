// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.sinks

/**
 * Whether the state stored in an external service can be replayed.
 */
enum class ExternalServiceReplay {
    /** The state can be replayed: it is sent again with the same idempotency keys. */
    Allowed,

    /** The state cannot be replayed, so the observer that produces it is not replayable. */
    Disallowed
}
