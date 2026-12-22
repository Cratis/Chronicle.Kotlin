// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress

class OAuthTokenEndpointErrorTests {

    @Test
    fun `reports the status and standard error code but never the body`() {
        assertFailure(
            401,
            """{"error":"invalid_client","error_description":"echoed-value"}""",
            "Token request failed with status 401: invalid_client"
        )
        assertFailure(400, """{"error":"echoed-value"}""", "Token request failed with status 400")
        assertFailure(502, "posted echoed-value", "Token request failed with status 502")
        assertFailure(
            200,
            """{"access_token":"t","expires_in":"echoed-value"}""",
            "Token response is not valid JSON"
        )
    }

    private fun assertFailure(status: Int, body: String, expected: String) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/connect/token") { exchange ->
            exchange.requestBody.readAllBytes()
            exchange.sendResponseHeaders(status, body.length.toLong())
            exchange.responseBody.use { it.write(body.toByteArray()) }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}/connect/token"
            val endpoint = OAuthTokenEndpoint(url, "client", "echoed-value", disableTls = true)

            val error = assertThrows(IllegalStateException::class.java) { endpoint.fetch() }

            assertEquals(expected, error.message)
            assertNull(error.cause)
        } finally {
            server.stop(0)
        }
    }
}
