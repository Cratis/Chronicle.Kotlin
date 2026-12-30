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

    private fun build(builder: IExternalServiceBuilder, name: String = "customers") = (builder as ExternalServiceBuilder).build(name, name)

    @Test
    fun `a service without writes sends no write part`() {
        assertFalse(build(ExternalServiceBuilder().http("https://api.example.com")).endpoint.hasWrites())
    }

    @Test
    fun `an http service carries its operations by name with role, method, route, headers and body`() {
        val writes = build(
            ExternalServiceBuilder()
                .http("https://api.example.com")
                .allowWrites()
                .httpUpsert("PutCustomer", "put", "/customers/{key}") { it.withHeader("X-Source", "chronicle") }
                .httpRemove("DeleteCustomer", "DELETE", "/customers/{key}") { it.withoutBody() }
                .httpRead("GetCustomer", "GET", "/customers/{key}")
        ).endpoint.writes

        assertTrue(writes.allowWrites)
        assertEquals(setOf("PutCustomer", "DeleteCustomer", "GetCustomer"), writes.operationsMap.keys)

        val upsert = writes.operationsMap.getValue("PutCustomer")
        assertEquals(Externalservices.ExternalServiceOperationRole.Upsert, upsert.role)
        assertEquals("PUT", upsert.method)
        assertEquals("/customers/{key}", upsert.route)
        assertEquals("chronicle", upsert.headersMap["X-Source"])
        assertEquals(Externalservices.ExternalServiceOperationBody.ReadModel, upsert.body)

        val remove = writes.operationsMap.getValue("DeleteCustomer")
        assertEquals(Externalservices.ExternalServiceOperationRole.Remove, remove.role)
        assertEquals(Externalservices.ExternalServiceOperationBody.Empty, remove.body)
        assertEquals(Externalservices.ExternalServiceOperationRole.Read, writes.operationsMap.getValue("GetCustomer").role)
    }

    @Test
    fun `a grpc service carries its operations by name with role, method and field mapping`() {
        val definition = build(
            ExternalServiceBuilder()
                .grpc("https://customers.example.com")
                .allowWrites()
                .grpcUpsert("Put", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent, "customer")
                .grpcRemove("Delete", "customers.Customers/Delete", "id", ExternalServiceIdempotency.Idempotent)
                .grpcRead("Get", "customers.Customers/Get", "id")
        )

        assertEquals(grpcEndpointType, definition.endpoint.typeValue)
        val operations = definition.endpoint.writes.operationsMap
        val upsert = operations.getValue("Put")
        assertEquals(Externalservices.ExternalServiceOperationRole.Upsert, upsert.role)
        assertEquals("customers.Customers/Put", upsert.method)
        assertEquals("id", upsert.keyField)
        assertEquals("customer", upsert.bodyField)
        assertEquals("", upsert.route)
        assertEquals("", operations.getValue("Delete").bodyField)
        assertEquals(Externalservices.ExternalServiceOperationRole.Read, operations.getValue("Get").role)
    }

    @Test
    fun `a grpc upsert without a body field makes the read model the request message`() {
        val upsert = build(ExternalServiceBuilder().grpc("https://c.example.com").grpcUpsert("Put", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent))
            .endpoint.writes.operationsMap.getValue("Put")

        assertEquals("", upsert.bodyField)
    }

    @Test
    fun `declaring an operation again replaces it`() {
        val operations = build(
            ExternalServiceBuilder().http("https://api.example.com")
                .httpUpsert("Put", "PUT", "/a/{key}")
                .httpUpsert("Put", "POST", "/b/{key}")
        ).endpoint.writes.operationsMap

        assertEquals(1, operations.size)
        assertEquals("/b/{key}", operations.getValue("Put").route)
    }

    @Test
    fun `an http route without the key placeholder is refused when building`() {
        val builder = ExternalServiceBuilder().http("https://api.example.com").httpUpsert("Put", "PUT", "/customers")

        val error = assertThrows<IllegalStateException> { build(builder, "Customers") }

        assertTrue(error.message!!.contains("'Put'") && error.message!!.contains("'Customers'") && error.message!!.contains("{key}"))
    }

    @Test
    fun `a grpc method that is not a service method is refused when building`() {
        val builder = ExternalServiceBuilder().grpc("https://c.example.com").grpcUpsert("Put", "Put", "id", ExternalServiceIdempotency.Idempotent)

        assertThrows<IllegalStateException> { build(builder) }
    }

    @Test
    fun `http operations on a grpc service are refused when building`() {
        val builder = ExternalServiceBuilder().grpc("https://c.example.com").httpUpsert("Put", "PUT", "/c/{key}")

        assertThrows<IllegalStateException> { build(builder) }
    }

    @Test
    fun `grpc operations on an http service are refused when building`() {
        val builder = ExternalServiceBuilder().http("https://api.example.com").grpcUpsert("Put", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent)

        assertThrows<IllegalStateException> { build(builder) }
    }

    @Test
    fun `operations on a database service are refused when building`() {
        val builder = ExternalServiceBuilder().postgreSql("db", "data", "user", "pw").httpRead("Get", "GET", "/c/{key}")

        assertThrows<IllegalStateException> { build(builder) }
    }

    @Test
    fun `a grpc operation without a key field is refused`() {
        assertThrows<IllegalArgumentException> { ExternalServiceBuilder().grpc("https://c.example.com").grpcRead("Get", "customers.Customers/Get", "") }
    }

    @Test
    fun `an http operation without a route is refused`() {
        assertThrows<IllegalArgumentException> { ExternalServiceBuilder().http("https://api.example.com").httpRead("Get", "GET", " ") }
    }

    @Test
    fun `a route can use the parts of a composite key and an operation can shape its request`() {
        val definition = ExternalServiceBuilder()
            .http("https://api.example.com")
            .allowWrites()
            .httpUpsert("PatchMember", "patch", "/groups/{group}/members/{member}") {
                it.withPatchBody()
                    .renameProperty("display_name", "DisplayName")
                    .omitProperty("Id")
                    .withValue("source", "chronicle")
            }
            .httpRead("ListMembers", "get", "/groups/{group}/members") {
                it.selectFromResponse("items").matchResponse("id", "{member}")
            }
            .httpRemove("MergeMember", "patch", "/m/{key}") { it.withMergePatchBody() }
            .let { (it as ExternalServiceBuilder).build("groups", "groups") }

        val operations = definition.endpoint.writes.operationsMap
        val patch = operations.getValue("PatchMember")
        assertEquals(Externalservices.ExternalServiceOperationBody.Patch, patch.body)
        assertEquals(mapOf("display_name" to "DisplayName"), patch.bodyMapMap)
        assertEquals(listOf("Id"), patch.bodyOmitList)
        assertEquals(mapOf("source" to "chronicle"), patch.bodyValuesMap)
        val list = operations.getValue("ListMembers")
        assertEquals("items", list.responsePath)
        assertEquals(mapOf("id" to "{member}"), list.responseMatchMap)
        assertEquals(Externalservices.ExternalServiceOperationBody.MergePatch, operations.getValue("MergeMember").body)
    }

    @Test
    fun `a route without any placeholder is refused`() {
        assertThrows<IllegalStateException> {
            (ExternalServiceBuilder().http("https://api.example.com").allowWrites().httpUpsert("P", "put", "/c") {}
                as ExternalServiceBuilder).build("svc", "svc")
        }
    }

    private val unspecified = Externalservices.ExternalServiceOperationIdempotency.Unspecified
    private val idempotent = Externalservices.ExternalServiceOperationIdempotency.Idempotent
    private val notIdempotent = Externalservices.ExternalServiceOperationIdempotency.NotIdempotent

    private fun httpOperations(configure: (IExternalServiceBuilder) -> IExternalServiceBuilder) =
        build(configure(ExternalServiceBuilder().http("https://api.example.com").allowWrites())).endpoint.writes.operationsMap

    @Test
    fun `each typed http declaration sends its verb and role and leaves the idempotency to the verb`() {
        val operations = httpOperations {
            it.httpPutUpsert("PutA", "/a/{key}")
                .httpPostUpsert("PostA", "/a/{key}")
                .httpPatchUpsert("PatchA", "/a/{key}")
                .httpDeleteRemove("DeleteA", "/a/{key}")
                .httpPostRemove("PostRemoveA", "/a/remove/{key}")
                .httpGetRead("GetA", "/a/{key}")
                .httpPostRead("PostReadA", "/a/read/{key}")
        }

        val expected = listOf(
            Triple("PutA", "PUT", Externalservices.ExternalServiceOperationRole.Upsert),
            Triple("PostA", "POST", Externalservices.ExternalServiceOperationRole.Upsert),
            Triple("PatchA", "PATCH", Externalservices.ExternalServiceOperationRole.Upsert),
            Triple("DeleteA", "DELETE", Externalservices.ExternalServiceOperationRole.Remove),
            Triple("PostRemoveA", "POST", Externalservices.ExternalServiceOperationRole.Remove),
            Triple("GetA", "GET", Externalservices.ExternalServiceOperationRole.Read),
            Triple("PostReadA", "POST", Externalservices.ExternalServiceOperationRole.Read)
        )
        expected.forEach { (name, method, role) ->
            val operation = operations.getValue(name)
            assertEquals(method, operation.method, name)
            assertEquals(role, operation.role, name)
            assertEquals(unspecified, operation.idempotency, name)
        }
    }

    @Test
    fun `idempotent and not idempotent on an http operation override the verb`() {
        val operations = httpOperations {
            it.httpPostUpsert("PostA", "/a/{key}") { op -> op.idempotent() }
                .httpDeleteRemove("DeleteA", "/a/{key}") { op -> op.notIdempotent() }
                .httpUpsert("Generic", "PATCH", "/g/{key}") { op -> op.idempotent() }
        }

        assertEquals(idempotent, operations.getValue("PostA").idempotency)
        assertEquals(notIdempotent, operations.getValue("DeleteA").idempotency)
        assertEquals(idempotent, operations.getValue("Generic").idempotency)
    }

    @Test
    fun `the last idempotency stated on an http operation wins`() {
        val operations = httpOperations { it.httpPutUpsert("PutA", "/a/{key}") { op -> op.idempotent().notIdempotent() } }

        assertEquals(notIdempotent, operations.getValue("PutA").idempotency)
    }

    @Test
    fun `a grpc write carries the idempotency it states`() {
        val operations = build(
            ExternalServiceBuilder()
                .grpc("https://customers.example.com")
                .allowWrites()
                .grpcUpsert("Put", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent, "customer")
                .grpcRemove("Delete", "customers.Customers/Delete", "id", ExternalServiceIdempotency.NotIdempotent)
                .grpcRead("Get", "customers.Customers/Get", "id")
        ).endpoint.writes.operationsMap

        assertEquals(idempotent, operations.getValue("Put").idempotency)
        assertEquals("customer", operations.getValue("Put").bodyField)
        assertEquals(notIdempotent, operations.getValue("Delete").idempotency)
        assertEquals(unspecified, operations.getValue("Get").idempotency)
    }

    @Test
    @Suppress("DEPRECATION")
    fun `the deprecated grpc write overloads still work and state nothing, which the kernel treats as not idempotent`() {
        val operations = build(
            ExternalServiceBuilder()
                .grpc("https://customers.example.com")
                .grpcUpsert("Put", "customers.Customers/Put", "id", "customer")
                .grpcRemove("Delete", "customers.Customers/Delete", "id")
        ).endpoint.writes.operationsMap

        assertEquals(unspecified, operations.getValue("Put").idempotency)
        assertEquals(unspecified, operations.getValue("Delete").idempotency)
    }

    @Test
    fun `idempotency round trips through the wire format`() {
        val operation = httpOperations { it.httpPostUpsert("PostA", "/a/{key}") { op -> op.idempotent() } }.getValue("PostA")

        val read = Externalservices.ExternalServiceOperation.parseFrom(operation.toByteArray())

        assertEquals(idempotent, read.idempotency)
    }

    @Test
    fun `an operation from a client that does not know idempotency reads as unspecified`() {
        val legacy = Externalservices.ExternalServiceOperation.newBuilder().setMethod("PUT").setRoute("/a/{key}").build()

        assertEquals(unspecified, Externalservices.ExternalServiceOperation.parseFrom(legacy.toByteArray()).idempotency)
    }

    @Test
    fun `the typed declarations still refuse a route without the key placeholder`() {
        val builder = ExternalServiceBuilder().http("https://api.example.com").httpPutUpsert("Put", "/customers")

        val error = assertThrows<IllegalStateException> { build(builder, "Customers") }

        assertTrue(error.message!!.contains("{key}"))
    }

    @Test
    fun `an operation declares the stored secrets it uses for headers and body properties`() {
        val definition = ExternalServiceBuilder()
            .http("https://api.example.com")
            .allowWrites()
            .httpPutUpsert("PutOrder", "/orders/{key}") {
                it.withSecretHeader("X-Api-Key", "orders-api-key")
                    .withSecretHeader("X-Customer-Token", "customer-{key}-token")
                    .withSecretValue("client_secret", "orders-client-secret")
                    .withHeader("X-Plain", "visible")
            }
            .httpDeleteRemove("DeleteOrder", "/orders/{key}") { it.withoutBody().withSecretHeader("X-Api-Key", "orders-api-key") }
            .let { (it as ExternalServiceBuilder).build("orders", "orders") }

        val operations = definition.endpoint.writes.operationsMap
        val put = operations.getValue("PutOrder")
        assertEquals(mapOf("X-Api-Key" to "orders-api-key", "X-Customer-Token" to "customer-{key}-token"), put.headerSecretsMap)
        assertEquals(mapOf("client_secret" to "orders-client-secret"), put.bodySecretsMap)
        assertEquals(mapOf("X-Plain" to "visible"), put.headersMap)
        assertTrue(put.bodyValuesMap.isEmpty())
        assertEquals(mapOf("X-Api-Key" to "orders-api-key"), operations.getValue("DeleteOrder").headerSecretsMap)
        assertTrue(operations.getValue("DeleteOrder").bodySecretsMap.isEmpty())
    }

    @Test
    fun `an operation without secrets declares none`() {
        val definition = ExternalServiceBuilder()
            .http("https://api.example.com")
            .allowWrites()
            .httpPutUpsert("PutOrder", "/orders/{key}")
            .let { (it as ExternalServiceBuilder).build("orders", "orders") }

        val put = definition.endpoint.writes.operationsMap.getValue("PutOrder")
        assertTrue(put.headerSecretsMap.isEmpty())
        assertTrue(put.bodySecretsMap.isEmpty())
    }

    @Test
    fun `a managed identity is carried in its own field with the scope and client id`() {
        val definition = ExternalServiceBuilder()
            .http("https://orders.example.com")
            .withManagedIdentity("api://orders/.default", "client-id")
            .let { (it as ExternalServiceBuilder).build("orders", "orders") }

        val http = definition.endpoint.http
        assertEquals("api://orders/.default", http.managedIdentity.scope)
        assertEquals("client-id", http.managedIdentity.clientId)
        assertFalse(http.hasAuthorization())
    }

    @Test
    fun `the system assigned managed identity has no client id`() {
        val definition = ExternalServiceBuilder()
            .http("https://orders.example.com")
            .withManagedIdentity("api://orders/.default")
            .let { (it as ExternalServiceBuilder).build("orders", "orders") }

        assertEquals("", definition.endpoint.http.managedIdentity.clientId)
    }

    @Test
    fun `the last authorization wins over a managed identity`() {
        val definition = ExternalServiceBuilder()
            .http("https://orders.example.com")
            .withManagedIdentity("api://orders/.default")
            .withBearerToken("token")
            .let { (it as ExternalServiceBuilder).build("orders", "orders") }

        assertFalse(definition.endpoint.http.hasManagedIdentity())
        assertEquals("token", definition.endpoint.http.authorization.value1.token)
    }

    @Test
    fun `a managed identity without a scope is refused`() {
        assertThrows<IllegalArgumentException> { ExternalServiceBuilder().http("https://orders.example.com").withManagedIdentity(" ") }
    }
}
