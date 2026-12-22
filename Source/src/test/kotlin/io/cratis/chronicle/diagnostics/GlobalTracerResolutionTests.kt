// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.api.GlobalOpenTelemetry
import io.opentelemetry.sdk.OpenTelemetrySdk
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** A client built, and used, before the application registers its SDK must not lock the global in. */
class GlobalTracerResolutionTests {

    @BeforeEach
    @AfterEach
    fun reset() = GlobalOpenTelemetry.resetForTest()

    @Test
    fun `using the client before an sdk is registered does not stop the sdk being registered`() = runBlocking {
        val traces = ChronicleTraces()
        traces.span("before") { }

        val exported = InMemorySpanExporter.create()
        GlobalOpenTelemetry.set(
            OpenTelemetrySdk.builder()
                .setTracerProvider(SdkTracerProvider.builder().addSpanProcessor(SimpleSpanProcessor.create(exported)).build())
                .build()
        )
        traces.span("after") { }

        assertEquals(listOf("after"), exported.finishedSpanItems.map { it.name })
    }
}
