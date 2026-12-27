// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.seeding

interface IEventSeedingService {
    /** @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the seeding. */
    suspend fun seed(vararg seeders: Any)
}
