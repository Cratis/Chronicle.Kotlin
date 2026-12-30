// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.secrets

/**
 * The write-only secret store of the kernel. A secret is set here and used by name, for instance by an HTTP external
 * service operation through [io.cratis.chronicle.externalServices.IHttpOperationBuilder.withSecretHeader]; there is no
 * way to read a value back.
 */
interface ISecrets {
    /**
     * Sets a secret, replacing one with the same name in the same scope.
     *
     * @param name The name of the secret.
     * @param value The value. It is encrypted by the kernel and never returned.
     * @param scope The scope to store it in; [SecretStoreScope.Namespace] is the namespace of this client's event store.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the command.
     */
    suspend fun set(name: String, value: String, scope: SecretStoreScope = SecretStoreScope.EventStore)

    /**
     * Removes a secret.
     *
     * @param name The name of the secret.
     * @param scope The scope it is stored in.
     * @return Whether the secret existed.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the command.
     */
    suspend fun remove(name: String, scope: SecretStoreScope = SecretStoreScope.EventStore): Boolean

    /**
     * Lists the secrets the event store sees: names and scopes only.
     *
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the query.
     */
    suspend fun list(): List<SecretDescription>
}
