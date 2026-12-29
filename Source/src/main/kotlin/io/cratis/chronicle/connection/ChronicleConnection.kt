// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import io.cratis.chronicle.ChronicleOptions.Companion.DEFAULT_MAX_MESSAGE_SIZE
import io.grpc.ClientInterceptor
import io.grpc.Grpc
import io.grpc.ManagedChannel
import io.opentelemetry.api.GlobalOpenTelemetry
import io.opentelemetry.api.OpenTelemetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

/**
 * Manages the gRPC channel lifecycle and exposes Chronicle service stubs.
 *
 * @param connectionString The connection string to connect with.
 * @param maxReceiveMessageSize The largest message, in bytes, accepted from the kernel. Defaults to 100 MB,
 *   matching the other Chronicle clients; `null` keeps grpc-java's default of 4 MB.
 */
class ChronicleConnection @JvmOverloads constructor(
    private val connectionString: ChronicleConnectionString,
    private val maxReceiveMessageSize: Int? = DEFAULT_MAX_MESSAGE_SIZE
) : AutoCloseable {

    init {
        require(connectionString.apiKey == null) {
            "API key authentication is not supported by the Chronicle kernel; use a client id and secret in the connection string."
        }
    }

    // Loaded once, up front: a missing or unreadable certificate file fails the connection setup here
    // rather than on every reconnect - or not at all until validation is switched on.
    private val tls = ChronicleTls.load(connectionString)
    private val srvResolver = SrvResolver()
    private val loadBalancerStrategy = LoadBalancerStrategy.forConnectionString(connectionString, tls)

    private val dialedChannels = DialedChannels()

    /**
     * The channel every stub holds. The [SwappableChannel] indirection is what makes
     * [rebuildChannel] possible: stubs live as long as this connection, while the managed
     * channel underneath is replaced whenever the session drops.
     */
    private val channelDelegate = lazy {
        val dialed = runBlocking(Dispatchers.IO) { dial() }
        kernelVersion = dialed.serverVersion
        SwappableChannel(dialed.channel)
    }
    private val channel: SwappableChannel by channelDelegate

    /** What the kernel advertised on the channel in use; nothing when the compatibility check was skipped. */
    @Volatile
    private var capabilities: Set<String> = emptySet()

    /** The preflight version of the current channel, or unknown while replacing a lost channel. */
    @Volatile
    private var kernelVersion: String? = null

    /**
     * Whether every reactor and reducer may share one observation call when the kernel supports it. On by default;
     * set it before the first observer starts.
     */
    internal var multiplexObservation: Boolean = true

    /** Where the propagators that inject trace context into calls come from; the global ones when not set. */
    internal var openTelemetry: OpenTelemetry? = null

    /** Who this client registers projections as. Empty when the program did not name itself; set before connecting. */
    internal var registrant: String = ""

    val services: ChronicleServices by lazy {
        ChronicleServices(channel).also {
            it.advertisedCapabilities = { capabilities }
            it.kernelVersion = { kernelVersion }
            it.multiplexedObservation.advertisedCapabilities = { capabilities }
            it.multiplexedObservation.enabled = { multiplexObservation }
            it.registrant = registrant
        }
    }

    private val connectionManagerDelegate = lazy {
        ConnectionManager(
            KeepAliveConnections(services.connection),
            refreshChannel = { rebuildChannel() }
        ).also {
            it.onConnectionLost = { kernelVersion = null }
            it.connect()
        }
    }
    private val connectionManager: ConnectionManager by connectionManagerDelegate

    /** Stands in for the connection manager's lifecycle when `skipKeepAlive=true`: there is no session to track. */
    private val standaloneLifecycle = ConnectionLifecycle()

    /** Tracks whether the client is connected, and under which connection ID. */
    val lifecycle: ConnectionLifecycle get() =
        if (connectionString.skipKeepAlive) standaloneLifecycle else connectionManager.lifecycle

    /** The current client connection ID. Rotates on every reconnect. */
    val connectionId: String get() =
        if (connectionString.skipKeepAlive) standaloneLifecycle.connectionId else connectionManager.connectionId

    /**
     * Dials a fresh managed channel for a newly resolved and selected server address.
     *
     * Every dial resolves again rather than reusing an earlier result: a `chronicle+srv://`
     * connection string is looked up via DNS through [srvResolver], then
     * [loadBalancerStrategy] picks one address from the result (or from the connection
     * string's explicit [ChronicleConnectionString.addresses] for a non-SRV, possibly
     * multi-host, connection string). A server that comes up, goes down, or a DNS record
     * that changes is therefore picked up on the next dial, and the OAuth token endpoint
     * follows the dialed address.
     */
    private suspend fun dial(): DialedChannel {
        val address = resolveAndSelect()
        val builder = Grpc.newChannelBuilderForAddress(
            address.host,
            address.port,
            connectionString.createCredentials(tls)
        )
        maxReceiveMessageSize?.let { builder.maxInboundMessageSize(it) }
        builder.intercept(interceptorsFor(address))
        val managed = builder.build()
        dialedChannels.hold(managed)
        try {
            val preflight = if (connectionString.skipCompatibilityCheck) null else CompatibilityPreflight.verify(managed)
            capabilities = preflight?.capabilities.orEmpty()
            return DialedChannel(managed, preflight?.serverVersion)
        } catch (error: Throwable) {
            dialedChannels.drop(managed)
            throw error
        }
    }

    private data class DialedChannel(val channel: ManagedChannel, val serverVersion: String?)

    /** The interceptors every call on a channel dialed for [address] goes through. */
    internal fun interceptorsFor(address: ChronicleServerAddress): List<ClientInterceptor> = listOf(
        BearerTokenInterceptor(createTokenProvider(address)),
        TraceContextInterceptor { openTelemetry?.propagators ?: GlobalOpenTelemetry.getOrNoop().propagators }
    )

    /**
     * Drops the current channel and dials a fresh one.
     *
     * Called by [ConnectionManager] before every reconnect attempt: the session that ran
     * on the previous channel is gone, and retrying on it could fail identically forever —
     * the address it dials was pinned when it was built. A closed connection ends the
     * reconnect loop instead of being reported as another lost connection.
     */
    private suspend fun rebuildChannel() {
        val dialed = try {
            dial()
        } catch (closed: ChronicleConnectionClosed) {
            throw CancellationException("The connection is closed", closed)
        }
        val previous = channel.swap(dialed.channel)
        kernelVersion = dialed.serverVersion
        // The kernel has already evicted the session that ran on it and dropped its
        // observers — nothing on the previous channel is worth draining.
        dialedChannels.drop(previous)
    }

    private suspend fun resolveAndSelect(): ChronicleServerAddress {
        val addresses = if (connectionString.isSrv) {
            srvResolver.resolve(connectionString.host, connectionString.srvNameServer)
        } else {
            connectionString.addresses
        }
        return loadBalancerStrategy.select(addresses)
    }

    private fun createTokenProvider(address: ChronicleServerAddress): ITokenProvider {
        // Asking for no authentication is deliberate and beats anything else the connection string carries.
        if (connectionString.noAuthentication) {
            return NoOpTokenProvider
        }

        val username = connectionString.username
            ?: ChronicleConnectionString.DEVELOPMENT_CLIENT
        val password = connectionString.password
            ?: ChronicleConnectionString.DEVELOPMENT_CLIENT_SECRET

        val scheme = if (connectionString.disableTls) "http" else "https"
        val tokenEndpoint =
            "$scheme://${address.host}:${address.port}/connect/token"

        return OAuthTokenProvider(
            tokenEndpoint,
            username,
            password,
            connectionString.disableTls,
            connectionString.skipTlsValidation,
            tls
        )
    }

    fun connect() {
        if (connectionString.skipKeepAlive) {
            connectWithoutKeepAlive()
            return
        }

        @Suppress("UNUSED_EXPRESSION")
        connectionManager
    }

    /**
     * Dials the channel and marks the connection as up, without a session: no keep-alive stream and no
     * watchdog. A dial failure is reported as a terminal failure, the way the session machinery would.
     */
    private fun connectWithoutKeepAlive() {
        try {
            channel
            standaloneLifecycle.markConnected(standaloneLifecycle.connectionId)
        } catch (error: Exception) {
            standaloneLifecycle.markTerminalFailure(error)
        }
    }

    /**
     * Stops reconnecting and closes every channel, also one that is still being dialed. In-flight calls get up
     * to five seconds to finish. The connection cannot be used again.
     */
    fun disconnect() {
        kernelVersion = null
        if (connectionManagerDelegate.isInitialized()) connectionManager.close()
        val open = dialedChannels.close()
        val inUse = if (channelDelegate.isInitialized()) channel.current else null
        open.filter { it !== inUse }.forEach { it.shutdownNow() }
        if (inUse != null && !inUse.isShutdown) {
            inUse.shutdown()
            if (!inUse.awaitTermination(5, TimeUnit.SECONDS)) {
                inUse.shutdownNow()
            }
        }
    }

    override fun close() = disconnect()
}
