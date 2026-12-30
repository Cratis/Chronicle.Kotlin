// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import Cratis.Chronicle.Contracts.Observation.Observation
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.ChronicleOptions
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleConnectionString
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.reflect.KClass

/** One request the test server received. */
class ReceivedRequest(val method: String, val path: String, val headers: Map<String, String>, val body: String)

/**
 * A local HTTP server acting as the external service a kernel reads and writes a read model through. It keeps what was
 * upserted per key so that the read-back sees it, answers 404 for a key it has never seen, and records every request.
 *
 * It listens on every interface, because the kernel runs in a container and reaches it through
 * [ExternalServiceKernelSupport.kernelFacingHost].
 */
class TestHttpService : AutoCloseable {
    private val server: HttpServer = HttpServer.create(InetSocketAddress(0), 0)
    private val state = ConcurrentHashMap<String, String>()
    val requests = CopyOnWriteArrayList<ReceivedRequest>()
    val port: Int get() = server.address.port

    init {
        server.createContext("/") { exchange -> handle(exchange) }
        server.start()
    }

    fun requestsOf(method: String): List<ReceivedRequest> = requests.filter { it.method == method }

    private fun handle(exchange: HttpExchange) {
        val body = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
        val headers = exchange.requestHeaders.entries.associate { it.key.lowercase() to it.value.joinToString(",") }
        requests += ReceivedRequest(exchange.requestMethod, exchange.requestURI.path, headers, body)
        val key = exchange.requestURI.path.substringAfterLast('/')
        var status = 200
        var response = ""
        when (exchange.requestMethod) {
            "PUT", "POST" -> { state[key] = body; response = body }
            "DELETE" -> { state.remove(key); status = 204 }
            "GET" -> {
                val stored = state[key]
                if (stored == null) status = 404 else response = stored
            }
        }
        val bytes = response.toByteArray()
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(status, if (status == 204) -1 else bytes.size.toLong())
        if (status != 204) exchange.responseBody.use { it.write(bytes) }
        exchange.close()
    }

    override fun close() = server.stop(0)
}

/**
 * Shared plumbing for the specs that run external service sinks against a real kernel. Opt in by pointing
 * `CHRONICLE_INTEGRATION_CONNECTION_STRING` at a development kernel of 19.283.0 or later (the idempotency specs need the kernel that refuses replay over a non-idempotent write). In CI (`CI` set) a missing
 * connection string fails instead of skipping.
 *
 * The kernel has to reach the test server on the machine running the specs. `host.docker.internal` is the default;
 * set `CHRONICLE_INTEGRATION_EXTERNAL_SERVICE_HOST` to another host name or address when it does not resolve there. A
 * kernel container on Linux needs `--add-host=host.docker.internal:host-gateway` for the default to work.
 */
object ExternalServiceKernelSupport {
    val connectionString: String? = System.getenv("CHRONICLE_INTEGRATION_CONNECTION_STRING")

    val kernelFacingHost: String = System.getenv("CHRONICLE_INTEGRATION_EXTERNAL_SERVICE_HOST") ?: "host.docker.internal"

    fun requireKernel() {
        if (System.getenv("CI") != null) {
            assertTrue(connectionString != null, "CHRONICLE_INTEGRATION_CONNECTION_STRING must be set in CI")
        } else {
            assumeTrue(connectionString != null, "Set CHRONICLE_INTEGRATION_CONNECTION_STRING to run against a kernel")
        }
    }

    fun options(vararg artifacts: KClass<*>): ChronicleOptions =
        ChronicleOptions(
            ChronicleConnectionString.parse(connectionString!!),
            artifacts = KnownClientArtifacts(*artifacts),
        )

    /** The observers of a store, as the kernel reports them. */
    suspend fun observersOf(storeName: String): List<Observation.ObserverInformation> {
        val connection = ChronicleConnection(ChronicleConnectionString.parse(connectionString!!))
        try {
            connection.connect()
            val request = Observation.AllObserversRequest.newBuilder()
                .setEventStore(storeName)
                .setNamespace("Default")
                .build()
            return connection.services.observers.getObservers(request).itemsList
        } finally {
            connection.close()
        }
    }

    suspend fun eventually(timeoutMs: Long = 30_000, accept: suspend () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!accept()) {
                delay(100)
            }
        }
    }

    /** Lets a condition stay unmet for [forMs] - the proof that something did not happen. */
    suspend fun staysTrue(forMs: Long = 3_000, hold: () -> Boolean) {
        val until = System.currentTimeMillis() + forMs
        while (System.currentTimeMillis() < until) {
            assertTrue(hold())
            delay(100)
        }
    }

    /**
     * Registers the external services on an event store that does not register its artifacts yet, then lets them
     * register. The kernel refuses a read model stored in a service it does not know, so the service has to exist
     * before the read model is registered.
     */
    suspend fun registerServicesThenArtifacts(
        client: ChronicleClient,
        storeName: String,
        registerServices: suspend (io.cratis.chronicle.IEventStore) -> Unit
    ): io.cratis.chronicle.IEventStore {
        val store = client.getEventStore(storeName)
        registerServices(store)
        store.registerAll()
        return store
    }
}
