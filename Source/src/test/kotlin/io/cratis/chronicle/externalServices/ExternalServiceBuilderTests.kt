// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.ExternalServices.Externalservices
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * An external service is one endpoint: HTTP, gRPC or a database. A gRPC endpoint is configured like an
 * HTTP one, with its own endpoint type.
 */
class ExternalServiceBuilderTests {

    private val grpcEndpointType = 3

    @Test
    fun `an http endpoint carries its url, authorization and headers`() {
        val definition = ExternalServiceBuilder()
            .http("https://api.example.com")
            .withBearerToken("token")
            .withHeader("X-Tenant", "acme")
            .let { (it as ExternalServiceBuilder).build("svc", "svc") }

        assertEquals(Externalservices.ExternalServiceEndpointType.Http, definition.endpoint.type)
        assertEquals("https://api.example.com", definition.endpoint.http.url)
        assertEquals("token", definition.endpoint.http.authorization.value1.token)
        assertEquals("acme", definition.endpoint.http.headersMap["X-Tenant"])
    }

    @Test
    fun `a grpc endpoint is of the grpc type and carries its url, authorization and headers as an http configuration`() {
        val definition = ExternalServiceBuilder()
            .grpc("https://spectrum.example.com")
            .withBearerToken("token")
            .withHeader("X-Tenant", "acme")
            .let { (it as ExternalServiceBuilder).build("spectrum", "spectrum") }

        assertEquals(grpcEndpointType, definition.endpoint.typeValue)
        assertEquals("https://spectrum.example.com", definition.endpoint.http.url)
        assertEquals("token", definition.endpoint.http.authorization.value1.token)
        assertEquals("acme", definition.endpoint.http.headersMap["X-Tenant"])
        assertFalse(definition.endpoint.hasDatabase())
    }

    @Test
    fun `an oauth http endpoint forwards the requested scope`() {
        val definition = ExternalServiceBuilder()
            .http("https://api.example.com")
            .withOAuth("https://auth.example.com", "client", "not-a-real-value", "api.read")
            .let { (it as ExternalServiceBuilder).build("svc", "svc") }

        val oauth = definition.endpoint.http.authorization.value2
        assertEquals("client", oauth.clientId)
        assertEquals("api.read", oauth.scope)
    }

    @Test
    fun `the last endpoint chosen wins`() {
        val httpLast = (ExternalServiceBuilder().grpc("https://a.example.com").http("https://b.example.com") as ExternalServiceBuilder).build("svc", "svc")
        val databaseLast = (ExternalServiceBuilder().grpc("https://a.example.com").postgreSql("db", "data", "user", "pw", 5432) as ExternalServiceBuilder).build("svc", "svc")

        assertEquals(Externalservices.ExternalServiceEndpointType.Http, httpLast.endpoint.type)
        assertEquals(Externalservices.ExternalServiceEndpointType.PostgreSql, databaseLast.endpoint.type)
        assertTrue(databaseLast.endpoint.hasDatabase())
    }

    @Test
    fun `a grpc endpoint without a descriptor set sends no schema, so the kernel uses reflection`() {
        val definition = ExternalServiceBuilder().grpc("https://spectrum.example.com").let { (it as ExternalServiceBuilder).build("spectrum", "spectrum") }

        assertFalse(definition.endpoint.hasSchema())
    }

    @Test
    fun `a grpc endpoint with a descriptor set sends it as the schema`() {
        val definition = ExternalServiceBuilder()
            .grpc("https://spectrum.example.com")
            .withGrpcDescriptorSet(byteArrayOf(10, 20, 30))
            .let { (it as ExternalServiceBuilder).build("spectrum", "spectrum") }

        assertEquals(Externalservices.GrpcSchemaSource.Descriptor, definition.endpoint.schema.source)
        assertEquals(listOf<Byte>(10, 20, 30), definition.endpoint.schema.fileDescriptorSet.toByteArray().toList())
        assertEquals("https://spectrum.example.com", definition.endpoint.http.url)
    }

    @Test
    fun `the descriptor set is copied, so a later change by the caller does not reach it`() {
        val set = byteArrayOf(1, 2, 3)
        val builder = ExternalServiceBuilder().grpc("https://spectrum.example.com").withGrpcDescriptorSet(set)
        set[0] = 99

        val definition = (builder as ExternalServiceBuilder).build("spectrum", "spectrum")

        assertEquals(listOf<Byte>(1, 2, 3), definition.endpoint.schema.fileDescriptorSet.toByteArray().toList())
    }

    @Test
    fun `going back to reflection drops the descriptor set`() {
        val definition = ExternalServiceBuilder()
            .grpc("https://spectrum.example.com")
            .withGrpcDescriptorSet(byteArrayOf(1))
            .withGrpcReflection()
            .let { (it as ExternalServiceBuilder).build("spectrum", "spectrum") }

        assertFalse(definition.endpoint.hasSchema())
    }

    @Test
    fun `a descriptor set is read from a file`() {
        val file = java.nio.file.Files.createTempFile("spectrum", ".desc")
        try {
            java.nio.file.Files.write(file, byteArrayOf(7, 8, 9))

            val definition = ExternalServiceBuilder()
                .grpc("https://spectrum.example.com")
                .withGrpcDescriptorSetFile(file)
                .let { (it as ExternalServiceBuilder).build("spectrum", "spectrum") }

            assertEquals(listOf<Byte>(7, 8, 9), definition.endpoint.schema.fileDescriptorSet.toByteArray().toList())
        } finally {
            java.nio.file.Files.deleteIfExists(file)
        }
    }

    @Test
    fun `an empty descriptor set is refused`() {
        assertThrows<IllegalArgumentException> { ExternalServiceBuilder().grpc("https://spectrum.example.com").withGrpcDescriptorSet(byteArrayOf()) }
    }

    @Test
    fun `a descriptor set on an endpoint that is not grpc is refused when building, naming the service`() {
        val builder = ExternalServiceBuilder().http("https://api.example.com").withGrpcDescriptorSet(byteArrayOf(1)) as ExternalServiceBuilder

        val error = assertThrows<IllegalStateException> { builder.build("api", "Api") }

        assertTrue(error.message!!.contains("'Api'"))
    }
}
