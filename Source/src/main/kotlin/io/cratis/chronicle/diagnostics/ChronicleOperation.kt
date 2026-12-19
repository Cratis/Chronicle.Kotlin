// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.api.trace.SpanKind

/** The operations the client reports, with the span each one is, and the attribute its outcome goes under. */
internal enum class ChronicleOperation(val spanName: String, val kind: SpanKind, val outcomeKey: String) {
    APPEND(WellKnownTelemetryNames.APPEND, SpanKind.CLIENT, WellKnownTelemetryNames.APPEND_OUTCOME),
    APPEND_MANY(WellKnownTelemetryNames.APPEND_MANY, SpanKind.CLIENT, WellKnownTelemetryNames.APPEND_OUTCOME),
    COMPENSATE(WellKnownTelemetryNames.COMPENSATE, SpanKind.CLIENT, WellKnownTelemetryNames.APPEND_OUTCOME),
    SCHEDULE_APPEND(WellKnownTelemetryNames.SCHEDULE_APPEND, SpanKind.CLIENT, WellKnownTelemetryNames.APPEND_OUTCOME),
    REACTOR_HANDLE(WellKnownTelemetryNames.REACTOR_HANDLE, SpanKind.CONSUMER, WellKnownTelemetryNames.OBSERVER_OUTCOME),
    REDUCER_HANDLE(WellKnownTelemetryNames.REDUCER_HANDLE, SpanKind.CONSUMER, WellKnownTelemetryNames.OBSERVER_OUTCOME)
}
