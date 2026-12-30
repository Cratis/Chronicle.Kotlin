// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.sinks

/**
 * Whether the state stored in an external service can be replayed. It is a policy that can only narrow what the write
 * operations allow: whether an operation is idempotent is declared on the operation, and [Allowed] over an operation
 * that is not idempotent is refused when the read model is registered.
 */
enum class ExternalServiceReplay {
    /**
     * The state can be replayed: it is sent again with the same idempotency keys. Refused when a write operation the
     * sink uses is not idempotent.
     */
    Allowed,

    /** The state cannot be replayed, so the observer that produces it is not replayable. */
    Disallowed,

    /**
     * Not stated: replay is allowed when every write operation the sink uses is idempotent, otherwise the observer is
     * not replayable. This is the default.
     */
    Derived
}
