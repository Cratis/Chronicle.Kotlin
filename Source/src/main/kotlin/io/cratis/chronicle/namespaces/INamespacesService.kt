// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.namespaces

interface INamespacesService {
    /**
     * Ensures a namespace exists in the event store, creating it if absent.
     *
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the command.
     */
    suspend fun ensure(namespaceName: String)

    /**
     * Lists all namespaces in the event store.
     *
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the query.
     */
    suspend fun getAll(): List<String>
}
