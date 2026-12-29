// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import Cratis.Chronicle.Contracts.Clients.Clients
import Cratis.Chronicle.Contracts.Clients.ConnectionServiceGrpcKt
import io.grpc.Status
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

/**
 * Keeps the Chronicle client connected.
 *
 * The kernel pushes a keep-alive down the
 * [Connect][ConnectionServiceGrpcKt.ConnectionServiceCoroutineStub.connect] stream once
 * per second, and for each one the client must call the separate unary
 * [connectionKeepAlive][ConnectionServiceGrpcKt.ConnectionServiceCoroutineStub.connectionKeepAlive]
 * RPC back. That is what keeps the kernel counting this client as connected; a client that
 * stops answering is evicted and its observers are unsubscribed, so reactors and reducers
 * go quiet while appends keep working.
 *
 * Eviction does not close the `Connect` stream, so a lost connection usually shows up as a
 * stream that simply goes silent. A watchdog therefore treats a gap between keep-alives as
 * a lost connection, and the session is re-established either way. So is a session an
 * observer reports the kernel no longer knows, through [ConnectionLifecycle.requestReconnect]:
 * the kernel restarted or evicted the client, and only a new connection id can recover.
 *
 * Every re-establishment first asks [refreshChannel] for a fresh channel — retrying on the
 * channel a session just died on could fail identically forever, because the address it
 * dials was pinned when the channel was built.
 *
 * The wait between attempts grows while sessions keep failing, and only starts over once a
 * session has stayed up for [HEALTHY_SESSION_MS]: a session the kernel drops right after it
 * was established must not bring the client — and every observer it re-registers — back
 * once a second.
 *
 * @param random The source of the jitter spreading out reconnect attempts.
 */
class ConnectionManager internal constructor(
    private val connections: IKeepAliveConnections,
    val lifecycle: ConnectionLifecycle,
    dispatcher: CoroutineDispatcher,
    private val currentTimeMillis: () -> Long,
    private val refreshChannel: suspend () -> Unit,
    private val random: Random
) {
    constructor(
        connections: IKeepAliveConnections,
        lifecycle: ConnectionLifecycle = ConnectionLifecycle(),
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        currentTimeMillis: () -> Long = System::currentTimeMillis,
        refreshChannel: suspend () -> Unit = {}
    ) : this(connections, lifecycle, dispatcher, currentTimeMillis, refreshChannel, Random)

    /** Stable client identity for the current connection, rotated on every reconnect. */
    val connectionId: String get() = lifecycle.connectionId

    private val kernelStatus = KernelStatusReport()

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private var connectJob: Job? = null

    /** Clears channel metadata before publishing the disconnect. Set before connecting. */
    internal var onConnectionLost: () -> Unit = {}

    /** Establishes the connection and keeps re-establishing it for as long as the client lives. */
    fun connect() {
        if (connectJob?.isActive == true) return
        connectJob = scope.launch { maintainConnection() }
    }

    /** Stops connecting and cancels the keep-alive. */
    fun disconnect() {
        connectJob?.cancel()
        connectJob = null
        markDisconnected()
    }

    private fun markDisconnected() {
        onConnectionLost()
        lifecycle.markDisconnected()
    }

    /** Releases every coroutine this connection owns. */
    fun close() {
        disconnect()
        scope.cancel()
    }

    private suspend fun maintainConnection() {
        var attempt = 0

        while (coroutineContext.isActive) {
            var startedAt = currentTimeMillis()
            try {
                // A drop condemns the channel the session ran on: gRPC redials dead
                // transports on its own, but the address it dials stays pinned to
                // whatever was resolved when the channel was built. Refreshing the
                // channel before every retry re-resolves DNS/SRV, re-selects a host,
                // and rebuilds authentication, so a replaced host or a changed record
                // is not retried forever.
                if (attempt > 0) refreshChannel()
                startedAt = currentTimeMillis()
                runSession()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Closing shuts down the channel under a running attempt; that is not a lost connection.
                coroutineContext.ensureActive()
                // Keep retrying even after a non-transient failure; callers waiting on
                // registration can fail promptly while a corrected server can recover.
                if (isTerminalFailure(e)) lifecycle.markTerminalFailure(e)
                System.err.println("[Chronicle] Connection lost: ${e.message}")
            }

            // A session that stayed up long enough worked, so the wait starts over. One the kernel
            // dropped right away keeps backing off, however it ended.
            if (currentTimeMillis() - startedAt >= HEALTHY_SESSION_MS) attempt = 0
            markDisconnected()
            attempt++
            delay(backoffFor(attempt))
        }
    }

    /**
     * Runs one connection: opens the stream, answers keep-alives, and returns once the
     * connection is lost. A silent stream counts as lost — see the class documentation.
     */
    private suspend fun runSession() = coroutineScope {
        val connectionId = lifecycle.connectionId
        val lastKeepAlive = AtomicLong(currentTimeMillis())

        val session = launch {
            connections.connect(buildRequest(connectionId)).collect {
                lastKeepAlive.set(currentTimeMillis())
                kernelStatus.observe(it)

                // Answering is what bumps LastSeen on the kernel. A failure here means the
                // connection is already gone, so let it surface rather than swallowing it.
                connections.answer(connectionId)

                lifecycle.markConnected(connectionId)
            }
        }

        // An observer told by the kernel that it no longer knows this connection ends the
        // session, so the client reconnects under a new connection id.
        val sessionLost = launch(start = CoroutineStart.UNDISPATCHED) {
            lifecycle.reconnectRequests.first { it == connectionId }
            System.err.println("[Chronicle] Kernel no longer knows connection $connectionId; reconnecting")
            session.cancel(CancellationException("The kernel no longer knows connection $connectionId"))
        }

        val watchdog = launch {
            while (isActive) {
                delay(WATCHDOG_INTERVAL_MS)
                if (currentTimeMillis() - lastKeepAlive.get() > KEEP_ALIVE_TIMEOUT_MS) {
                    session.cancel(CancellationException("No keep-alive within ${KEEP_ALIVE_TIMEOUT_MS}ms"))
                    return@launch
                }
            }
        }

        session.join()
        watchdog.cancel()
        sessionLost.cancel()
    }

    private fun isTerminalFailure(error: Exception): Boolean {
        val status = Status.fromThrowable(error).code
        return status == Status.Code.UNAUTHENTICATED || status == Status.Code.PERMISSION_DENIED ||
            error is ChronicleServerIncompatible
    }

    private fun buildRequest(connectionId: String): Clients.ConnectRequest {
        val process = ProcessHandle.current()
        return Clients.ConnectRequest.newBuilder()
            .setConnectionId(connectionId)
            .setClientVersion("1.0.0")
            .setIsRunningWithDebugger(false)
            .setProcessId(process.pid().toInt())
            .setProcessPath(process.info().command().orElse(""))
            .setMachineName(InetAddress.getLocalHost().hostName)
            .setClientType(CLIENT_TYPE)
            .build()
    }

    /**
     * Exponential backoff, jittered so a fleet of clients that lost the same kernel does not
     * come back in lockstep and knock it over again.
     */
    private fun backoffFor(attempt: Int): Long {
        val ceiling = minOf(BASE_BACKOFF_MS shl (attempt - 1).coerceAtMost(MAX_BACKOFF_SHIFT), MAX_BACKOFF_MS)
        return ceiling / 2 + random.nextLong(ceiling / 2 + 1)
    }

    companion object {
        private const val CLIENT_TYPE = "Kotlin"

        /** How often the watchdog checks that keep-alives are still arriving. */
        internal const val WATCHDOG_INTERVAL_MS = 1_000L

        /**
         * How long without a keep-alive means the connection is dead. The kernel emits one
         * per second and evicts clients whose `LastSeen` falls more than five seconds behind,
         * which is the threshold the C# client uses too.
         */
        internal const val KEEP_ALIVE_TIMEOUT_MS = 5_000L

        /** How long a session must stay up before the wait between attempts starts over. */
        internal const val HEALTHY_SESSION_MS = 30_000L

        private const val BASE_BACKOFF_MS = 1_000L
        private const val MAX_BACKOFF_MS = 30_000L
        private const val MAX_BACKOFF_SHIFT = 16
    }
}
