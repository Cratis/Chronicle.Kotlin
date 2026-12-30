// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

/**
 * Whether repeating a write operation of an external service leaves the same result.
 *
 * This is a statement about the operation, not about the `Idempotency-Key` header. The header is the mechanism
 * Chronicle sends with every write; stating an operation idempotent says the service honors it, or that the write is
 * naturally repeatable, such as a `PUT` that replaces the whole resource. A replay can only go through idempotent writes.
 */
enum class ExternalServiceIdempotency {
    /** Repeating the operation leaves the same result. */
    Idempotent,

    /** Repeating the operation can change the result again. */
    NotIdempotent
}
