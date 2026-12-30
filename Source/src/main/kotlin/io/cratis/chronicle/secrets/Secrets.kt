// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.secrets

import Cratis.Chronicle.Contracts.Secrets.SecretsGrpcKt
import Cratis.Chronicle.Contracts.Secrets.SecretsOuterClass
import io.cratis.chronicle.refuseUnsuccessful
import java.time.OffsetDateTime

/**
 * @param eventStoreName The event store.
 * @param namespaceName The namespace of the client, used for [SecretStoreScope.Namespace].
 * @param stub The kernel's secrets service.
 * @param ensureEventStore Makes sure the event store exists before a secret is stored in it.
 */
class Secrets(
    private val eventStoreName: String,
    private val namespaceName: String,
    private val stub: SecretsGrpcKt.SecretsCoroutineStub,
    private val ensureEventStore: suspend () -> Unit = {}
) : ISecrets {
    override suspend fun set(name: String, value: String, scope: SecretStoreScope) {
        if (scope == SecretStoreScope.Global) {
            val result = stub.setGlobalSecret(
                SecretsOuterClass.SetGlobalSecretRequest.newBuilder().setName(name).setValue(value).build()
            )
            refuseUnsuccessful("set secret '$name'", result.isAuthorized, result.authorizationFailureReason, result.exceptionMessagesList, result.validationResultsList.map { it.message })
            return
        }

        ensureEventStore()
        val result = stub.setSecret(
            SecretsOuterClass.SetSecretRequest.newBuilder()
                .setEventStore(eventStoreName)
                .setNamespace(namespaceOf(scope))
                .setName(name)
                .setValue(value)
                .build()
        )
        refuseUnsuccessful("set secret '$name'", result.isAuthorized, result.authorizationFailureReason, result.exceptionMessagesList, result.validationResultsList.map { it.message })
    }

    override suspend fun remove(name: String, scope: SecretStoreScope): Boolean {
        if (scope == SecretStoreScope.Global) {
            val result = stub.removeGlobalSecret(SecretsOuterClass.RemoveGlobalSecretRequest.newBuilder().setName(name).build())
            refuseUnsuccessful("remove secret '$name'", result.isAuthorized, result.authorizationFailureReason, result.exceptionMessagesList, result.validationResultsList.map { it.message })
            return result.response
        }

        val result = stub.removeSecret(
            SecretsOuterClass.RemoveSecretRequest.newBuilder()
                .setEventStore(eventStoreName)
                .setNamespace(namespaceOf(scope))
                .setName(name)
                .build()
        )
        refuseUnsuccessful("remove secret '$name'", result.isAuthorized, result.authorizationFailureReason, result.exceptionMessagesList, result.validationResultsList.map { it.message })
        return result.response
    }

    override suspend fun list(): List<SecretDescription> {
        val result = stub.allSecrets(SecretsOuterClass.AllSecretsRequest.newBuilder().setEventStore(eventStoreName).build())
        refuseUnsuccessful("list secrets", result.isAuthorized, "", result.exceptionMessagesList, result.validationResultsList.map { it.message })
        return result.dataList.map {
            SecretDescription(
                it.name,
                when (it.scope) {
                    SecretsOuterClass.SecretScope.Global -> SecretStoreScope.Global
                    SecretsOuterClass.SecretScope.Namespace -> SecretStoreScope.Namespace
                    else -> SecretStoreScope.EventStore
                },
                it.namespace,
                if (it.hasModified()) runCatching { OffsetDateTime.parse(it.modified.value) }.getOrNull() else null
            )
        }
    }

    private fun namespaceOf(scope: SecretStoreScope): String = if (scope == SecretStoreScope.Namespace) namespaceName else ""
}
