// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.google.gson.annotations.SerializedName
import java.net.SocketException
import java.net.URI
import java.net.URLEncoder
import java.net.UnknownHostException
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.nio.channels.ClosedChannelException
import java.nio.charset.StandardCharsets
import javax.net.ssl.SSLException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Builds an [HttpClient] honoring the `disableTls`/`skipTlsValidation` connection string options —
 * shared by [OAuthTokenEndpoint] and [LeastConnectionsLoadBalancerStrategy].
 *
 * When TLS is enabled, [skipTlsValidation] defaults to `true`, accepting any certificate via
 * [InsecureTrustManager]. Set it to `false` to require full certificate chain validation against
 * the platform default trust manager instead - or against the certificate authorities in
 * `caCertificatePath`, presenting the client certificate in `certificatePath`, when [tls] carries them.
 */
internal fun createChronicleHttpClient(
    disableTls: Boolean,
    skipTlsValidation: Boolean,
    tls: ChronicleTls = ChronicleTls.NONE
): HttpClient = when {
    disableTls -> HttpClient.newHttpClient()
    skipTlsValidation || !tls.isEmpty -> HttpClient.newBuilder().sslContext(tls.sslContext(skipTlsValidation)).build()
    else -> HttpClient.newHttpClient()
}

/**
 * The OAuth 2.0 token endpoint tokens are fetched from using the client credentials flow.
 *
 * @param tokenEndpoint The full URL of the /connect/token endpoint.
 * @param clientId The OAuth client identifier.
 * @param clientSecret The OAuth client secret.
 * @param disableTls Whether TLS is disabled for the token request.
 * @param skipTlsValidation Whether to accept any TLS certificate for the token request instead of
 *   validating it against the platform default trust manager. Defaults to `true`.
 */
internal class OAuthTokenEndpoint(
    private val tokenEndpoint: String,
    private val clientId: String,
    private val clientSecret: String,
    disableTls: Boolean = false,
    skipTlsValidation: Boolean = true,
    tls: ChronicleTls = ChronicleTls.NONE
) {
    /**
     * An access token as returned by the endpoint.
     *
     * @property accessToken The Bearer token value.
     * @property expiresInSeconds The token's lifetime — `expires_in` is recommended but not
     *   required by OAuth2, so it can be absent.
     */
    internal data class Token(
        val accessToken: String,
        val expiresInSeconds: Long? = null
    )

    private class TokenResponse(
        @SerializedName("access_token") val accessToken: String?,
        @SerializedName("expires_in") val expiresInSeconds: Long?
    )

    private val httpClient = createChronicleHttpClient(disableTls, skipTlsValidation, tls)
    private val gson = Gson()

    /** Fetches a fresh token, throwing when the endpoint cannot produce one. */
    fun fetch(): Token {
        val body = buildString {
            append(encode("grant_type")).append('=').append(encode("client_credentials"))
            append('&')
            append(encode("client_id")).append('=').append(encode(clientId))
            append('&')
            append(encode("client_secret")).append('=').append(encode(clientSecret))
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create(tokenEndpoint))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()

        val response = send(request)
        if (response.statusCode() != 200) {
            val errorCode = standardErrorCode(response.body())?.let { ": $it" }.orEmpty()
            throw IllegalStateException("Token request failed with status ${response.statusCode()}$errorCode")
        }

        return parseToken(response.body())
    }

    // An endpoint, proxy or gateway can echo request values in the body, and these errors reach
    // logs. Both parsers quote what they reject, so their exceptions are not kept as the cause.
    private fun parseToken(body: String): Token {
        val token = try {
            gson.fromJson(body, TokenResponse::class.java)
        } catch (_: JsonParseException) {
            null
        }
        val accessToken = token?.accessToken
        check(!accessToken.isNullOrEmpty()) { "Token request returned status 200 without a valid token" }
        return Token(accessToken, token.expiresInSeconds)
    }

    private fun send(request: HttpRequest): HttpResponse<String> = try {
        httpClient.send(request, HttpResponse.BodyHandlers.ofString())
    } catch (e: InterruptedException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (generateSequence<Throwable>(e) { it.cause }.any(::isConnectionFailure)) throw e
        throw IllegalStateException("Token response could not be read")
    }

    // These never carry response content, and their messages are what a user needs to fix the setup.
    private fun isConnectionFailure(e: Throwable) =
        e is SocketException || e is SSLException || e is UnknownHostException ||
            e is HttpTimeoutException || e is ClosedChannelException

    private fun standardErrorCode(body: String): String? = try {
        val error = (JsonParser.parseString(body) as? JsonObject)?.get("error") as? JsonPrimitive
        error?.asString?.takeIf { it in STANDARD_ERROR_CODES }
    } catch (_: JsonParseException) {
        null
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8)

    private companion object {
        val STANDARD_ERROR_CODES = setOf(
            "invalid_request",
            "invalid_client",
            "invalid_grant",
            "unauthorized_client",
            "unsupported_grant_type",
            "invalid_scope",
            "access_denied",
            "unsupported_response_type",
            "server_error",
            "temporarily_unavailable"
        )
    }
}
