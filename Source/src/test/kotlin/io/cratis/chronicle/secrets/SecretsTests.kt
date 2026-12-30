// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.secrets

import Cratis.Chronicle.Contracts.Secrets.SecretsGrpcKt
import Cratis.Chronicle.Contracts.Secrets.SecretsOuterClass
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SecretsTests {
    private val stub = mockk<SecretsGrpcKt.SecretsCoroutineStub>()
    private val secrets = Secrets("store", "tenant-a", stub)

    private val ok = SecretsOuterClass.CommandResult.newBuilder().setIsAuthorized(true).build()

    @Test
    fun `set defaults to the event store scope with no namespace`() = runBlocking {
        val request = slot<SecretsOuterClass.SetSecretRequest>()
        coEvery { stub.setSecret(capture(request), any()) } returns ok

        secrets.set("orders-api-key", "v")

        assertEquals("store", request.captured.eventStore)
        assertEquals("", request.captured.namespace)
        assertEquals("orders-api-key", request.captured.name)
        assertEquals("v", request.captured.value)
    }

    @Test
    fun `set in the namespace scope uses the namespace of the client`() = runBlocking {
        val request = slot<SecretsOuterClass.SetSecretRequest>()
        coEvery { stub.setSecret(capture(request), any()) } returns ok

        secrets.set("n", "v", SecretStoreScope.Namespace)

        assertEquals("tenant-a", request.captured.namespace)
    }

    @Test
    fun `set in the global scope calls the global command`() = runBlocking {
        val request = slot<SecretsOuterClass.SetGlobalSecretRequest>()
        coEvery { stub.setGlobalSecret(capture(request), any()) } returns ok

        secrets.set("shared", "v", SecretStoreScope.Global)

        assertEquals("shared", request.captured.name)
        assertEquals("v", request.captured.value)
        coVerify(exactly = 0) { stub.setSecret(any(), any()) }
    }

    @Test
    fun `a refused set is reported without the value`() {
        coEvery { stub.setSecret(any(), any()) } returns SecretsOuterClass.CommandResult.newBuilder()
            .setIsAuthorized(true).addExceptionMessages("nope").build()

        val refused = assertThrows<ChronicleCommandRejected> { runBlocking { secrets.set("n", "very-secret-value") } }

        assertTrue(refused.message!!.contains("nope"))
        assertFalse(refused.message!!.contains("very-secret-value"))
    }

    @Test
    fun `remove reports whether the secret existed and addresses the scope`() = runBlocking {
        val request = slot<SecretsOuterClass.RemoveSecretRequest>()
        coEvery { stub.removeSecret(capture(request), any()) } returns
            SecretsOuterClass.CommandResult_Boolean.newBuilder().setIsAuthorized(true).setResponse(true).build()

        assertTrue(secrets.remove("n", SecretStoreScope.Namespace))
        assertEquals("tenant-a", request.captured.namespace)
        assertEquals("n", request.captured.name)
    }

    @Test
    fun `remove in the global scope calls the global command`() = runBlocking {
        coEvery { stub.removeGlobalSecret(any(), any()) } returns
            SecretsOuterClass.CommandResult_Boolean.newBuilder().setIsAuthorized(true).setResponse(false).build()

        assertFalse(secrets.remove("shared", SecretStoreScope.Global))
    }

    @Test
    fun `list returns names and scopes of the event store`() = runBlocking {
        val request = slot<SecretsOuterClass.AllSecretsRequest>()
        coEvery { stub.allSecrets(capture(request), any()) } returns
            SecretsOuterClass.QueryResult_IEnumerable_SecretInformationResponse.newBuilder()
                .setIsAuthorized(true)
                .addData(
                    SecretsOuterClass.SecretInformationResponse.newBuilder().setName("a").setScope(SecretsOuterClass.SecretScope.Global)
                        .setModified(SecretsOuterClass.SerializableDateTimeOffset.newBuilder().setValue("2026-01-15T12:30:00.0000000+02:00")).build()
                )
                .addData(
                    SecretsOuterClass.SecretInformationResponse.newBuilder().setName("b").setScope(SecretsOuterClass.SecretScope.Namespace)
                        .setNamespace("tenant-a").build()
                )
                .build()

        val listed = secrets.list()

        assertEquals("store", request.captured.eventStore)
        assertEquals(listOf("a", "b"), listed.map { it.name })
        assertEquals(listOf(SecretStoreScope.Global, SecretStoreScope.Namespace), listed.map { it.scope })
        assertEquals("tenant-a", listed[1].namespace)
        assertEquals(2026, listed[0].modified!!.year)
        assertNull(listed[1].modified)
    }
}
