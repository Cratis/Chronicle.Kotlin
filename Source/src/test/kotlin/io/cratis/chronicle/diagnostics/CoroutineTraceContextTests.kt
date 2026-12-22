// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.api.trace.Span
import io.opentelemetry.sdk.OpenTelemetrySdk
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.Executors

/** The span a coroutine opened stays its own across suspension and threads, and never leaks into another. */
class CoroutineTraceContextTests {

    private lateinit var exported: InMemorySpanExporter
    private lateinit var traces: ChronicleTraces

    @BeforeEach
    fun establish() {
        exported = InMemorySpanExporter.create()
        traces = ChronicleTraces(
            OpenTelemetrySdk.builder()
                .setTracerProvider(SdkTracerProvider.builder().addSpanProcessor(SimpleSpanProcessor.create(exported)).build())
                .build()
        )
    }

    @Test
    fun `a coroutine suspended inside a span does not become the parent of another on the same thread`() {
        val executor = Executors.newSingleThreadExecutor()
        val single = executor.asCoroutineDispatcher()
        try {
            runBlocking(single) {
                val a = async { traces.span("a") { yield(); yield() } }
                val b = async { traces.span("b") { } }
                awaitAll(a, b)
            }
        } finally {
            executor.shutdownNow()
        }

        val b = exported.finishedSpanItems.single { it.name == "b" }
        assertFalse(b.parentSpanContext.isValid)
    }

    @Test
    fun `the span is still current after a suspension that resumes on another thread and not current afterwards`() = runBlocking {
        var seenAfterDelay: String? = null
        var inside: String? = null
        withContext(Dispatchers.Default) {
            traces.span("outer") {
                inside = Span.current().spanContext.spanId
                delay(20)
                seenAfterDelay = Span.current().spanContext.spanId
            }
            assertFalse(Span.current().spanContext.isValid)
        }

        assertTrue(inside!!.isNotEmpty())
        assertEquals(inside, seenAfterDelay)
        assertEquals(exported.finishedSpanItems.single().spanId, seenAfterDelay)
    }
}
