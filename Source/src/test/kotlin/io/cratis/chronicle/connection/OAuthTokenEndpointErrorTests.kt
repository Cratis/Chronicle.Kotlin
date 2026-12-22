// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.net.ConnectException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class OAuthTokenEndpointErrorTests {

    private val noToken = "Token request returned status 200 without a valid token"
    private val unreadable = "Token response could not be read"

    private val expectedErrors = listOf(
        response(401, """{"error":"invalid_client","error_description":"echoed-value"}""") to
            "Token request failed with status 401: invalid_client",
        response(400, """{"error":"echoed-value"}""") to "Token request failed with status 400",
        response(502, "posted echoed-value") to "Token request failed with status 502",
        response(200, """{"access_token":"t","expires_in":"echoed-value"}""") to noToken,
        response(200, """{"other":"echoed-value"}""") to noToken,
        response(200, "") to noToken,
        "HTTP/1.1 echoed-value\r\n\r\n" to unreadable,
        "HTTP/1.1 200 OK\r\nechoed value: x\r\n\r\n" to unreadable,
        "HTTP/1.1 200 OK\r\nContent-Length: echoed-value\r\n\r\n" to unreadable,
        "HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\nzechoed-value\r\n" to unreadable
    )

    @Test
    fun `reports the status and standard error code but never the response content`() {
        ServerSocket(0, 0, InetAddress.getByName("127.0.0.1")).use { listener ->
            thread(isDaemon = true) { expectedErrors.forEach { (response, _) -> answer(listener, response) } }
            val url = "http://127.0.0.1:${listener.localPort}/connect/token"

            expectedErrors.forEach { (_, expected) ->
                val endpoint = OAuthTokenEndpoint(url, "client", "echoed-value", disableTls = true)

                val error = assertThrows(IllegalStateException::class.java) { endpoint.fetch() }

                assertEquals(expected, error.message)
                assertNull(error.cause)
            }
        }
    }

    @Test
    fun `keeps the diagnostics of a failed connection`() {
        val port = ServerSocket(0, 0, InetAddress.getByName("127.0.0.1")).use { it.localPort }
        val endpoint = OAuthTokenEndpoint("http://127.0.0.1:$port/connect/token", "client", "value", disableTls = true)

        assertThrows(ConnectException::class.java) { endpoint.fetch() }
    }

    private fun response(status: Int, body: String) =
        "HTTP/1.1 $status Status\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"

    private fun answer(listener: ServerSocket, response: String) = listener.accept().use { socket ->
        val request = socket.getInputStream().bufferedReader()
        val headers = generateSequence { request.readLine() }.takeWhile { it.isNotEmpty() }.toList()
        val length = headers.first { it.startsWith("Content-Length:", ignoreCase = true) }.substringAfter(':')
        repeat(length.trim().toInt()) { request.read() }
        socket.getOutputStream().write(response.toByteArray())
    }
}
