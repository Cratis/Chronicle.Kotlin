// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import Cratis.Chronicle.Contracts.Clients.Clients
import Cratis.Chronicle.Contracts.Clients.ConnectionServiceGrpcKt
import io.grpc.Attributes
import io.grpc.Grpc
import io.grpc.InsecureChannelCredentials
import io.grpc.InsecureServerCredentials
import io.grpc.Server
import io.grpc.ServerTransportFilter
import kotlinx.coroutines.CompletableDeferred
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class ClosingDuringDialTests {
    private lateinit var server: Server
    private lateinit var connection: ChronicleConnection
    private val dialing = CountDownLatch(1)
    private val finishDial = CompletableDeferred<Unit>()
    private val transportClosed = CountDownLatch(1)

    @BeforeEach
    fun establish() {
        server = Grpc.newServerBuilderForPort(0, InsecureServerCredentials.create())
            .addService(object : ConnectionServiceGrpcKt.ConnectionServiceCoroutineImplBase() {
                override suspend fun checkCompatibility(request: Clients.CompatibilityRequest): Clients.CompatibilityResponse {
                    dialing.countDown()
                    finishDial.await()
                    return Clients.CompatibilityResponse.newBuilder().setIsCompatible(true).build()
                }
            })
            .addTransportFilter(object : ServerTransportFilter() {
                override fun transportTerminated(transportAttrs: Attributes?) = transportClosed.countDown()
            }).build().start()
        // Without authentication the dialed channel is the only transport; a token request would add another.
        connection = ChronicleConnection(ChronicleConnectionString.parse(
            "chronicle://127.0.0.1:${server.port}?disableTls=true&skipKeepAlive=true&auth=none"))
    }

    @AfterEach
    fun destroy() {
        finishDial.complete(Unit)
        server.shutdownNow()
    }

    @Test
    fun `closing while the channel is being dialed closes that channel`() {
        val connecting = thread { connection.connect() }
        assertTrue(dialing.await(10, TimeUnit.SECONDS))

        connection.close()
        finishDial.complete(Unit)
        connecting.join(10_000)

        assertTrue(transportClosed.await(5, TimeUnit.SECONDS), "The dialed channel is still open")
        assertFalse(connection.lifecycle.isConnected)
    }

    @Test
    fun `a closed connection does not open a channel`() {
        connection.close()

        assertThrows(IllegalStateException::class.java) { connection.services }
        assertEquals(1, dialing.count)
    }

    @Test
    fun `a channel dialed after closing is shut down`() {
        val channels = DialedChannels()
        channels.close()
        val late = Grpc.newChannelBuilder("127.0.0.1:${server.port}", InsecureChannelCredentials.create()).build()

        assertThrows(ChronicleConnectionClosed::class.java) { channels.hold(late) }
        assertTrue(late.isShutdown)
    }
}
