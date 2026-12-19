---
title: Tracing
description: Trace Chronicle appends and observer handling from the JVM client with OpenTelemetry, and the span names and attributes it reports.
---

A request comes in, a command appends an event, a reactor picks it up and calls
something else. When that takes eight seconds, the question is which part of it
did — and without Chronicle in the trace, the answer is a gap.

The client reports spans through the OpenTelemetry API, so Chronicle work nests
under whatever span your application was already in.

## Turning it on

Nothing, if your application already runs the OpenTelemetry SDK. The client
depends on the API alone, which no-ops until an SDK is registered, so:

- an application that never instruments pays a virtual call and nothing else
- an application that does gets Chronicle spans without configuring the client

If your application holds its own `OpenTelemetry` rather than registering it
globally, hand it over:

<!-- validate: skip -->

```kotlin
val options = ChronicleOptions.development().copy(openTelemetry = myOpenTelemetry)
```

## What you get

The client follows the [Cratis OpenTelemetry convention](https://github.com/Cratis/Architecture/blob/main/decisions/0001-opentelemetry-convention.md).
Every span is reported under the `Cratis.Chronicle.Client` instrumentation scope,
versioned with the client package. The names are available as constants on
`WellKnownTelemetryNames`.

- `cratis.chronicle.client.event_sequence.append` (Client): An event is appended
- `cratis.chronicle.client.event_sequence.append_many` (Client): A batch is
  appended
- `cratis.chronicle.client.event_sequence.compensate` (Client): A compensating
  event is appended
- `cratis.chronicle.client.event_sequence.schedule_append` (Client): An event is
  scheduled to be appended
- `cratis.chronicle.client.reactor.handle` (Consumer): A reactor handles an
  event or a batch
- `cratis.chronicle.client.reducer.handle` (Consumer): A reducer folds an event
  or a batch

The spans carry these attributes:

- `cratis.event_type.id`: Single-event appends and per-event observations
- `cratis.event_type.generation`: Single-event appends and per-event
  observations
- `cratis.event_source.type`: Appends and observations, when the event has one
- `cratis.event_sequence.id`: All
- `cratis.event_store.name`: All appends; per-event observations
- `cratis.event_store.namespace`: All appends; per-event observations
- `cratis.event_sequence.number`: Per-event observations
- `cratis.event.count`: Batch appends and batch observations
- `cratis.observer.id`: Observations
- `cratis.observer.type`: Observations: `reactor` or `reducer`
- `cratis.replay`: Per-event observations
- `cratis.correlation_id`: Appends and per-event observations
- `cratis.chronicle.event_sequence.outcome`: Appends: `success`, `rejected`,
  `error` or `cancelled`
- `cratis.chronicle.observer.outcome`: Observations: `success`, `error` or
  `cancelled`
- `error.type`: A failed span

Each span also carries an `outcome` event. An append the kernel refuses ends its
span with an error status and `error.type=rejected`. A handler that throws ends
its span with an error status, `error.type` set to the exception class, and an
`exception` event holding `exception.type` only.

### What is never recorded

- event source ids: neither the old `chronicle.event_source_id` nor any new
  equivalent
- exception messages, status descriptions and stack traces
- event payloads

To follow everything that happened for one operation, query on
`cratis.correlation_id`.

## Trace context

Every gRPC call the client makes, unary or streaming, carries the W3C
`traceparent` and `tracestate` of the span that was current when the call was
made, so the kernel's own spans join your trace. The propagators come from the
`openTelemetry` option when you set one, otherwise from the global
OpenTelemetry. The `authorization` header is never touched.

Baggage is limited to `cratis.correlation_id`, and only when it is a valid UUID.
Anything else in the caller's baggage stays in the process.

Spans follow coroutines: a span stays current across suspension and when the
coroutine resumes on another thread, and a coroutine never sees the span of
another.

## Reading a trace

An observation span is not a child of the append that produced the event. They
are separate pieces of work, often in separate processes, connected by the
correlation id rather than by span parentage. Query on `cratis.correlation_id`
to see everything that happened for one operation.

Inside a reactor, anything else instrumented — an outgoing HTTP call, a database
query — nests under the observation span, because the span is made current for
the duration of the handler.

## Migrating from 7.19 and earlier

This is a naming change and, separately, a privacy change.

**Naming.** Span names and the scope change in this release, so dashboards,
alerts and subscriptions that match them need updating. A subscription limited
to `Cratis.*` now sees the client.

Renamed spans and scope, old to new:

- scope `io.cratis.chronicle` to scope `Cratis.Chronicle.Client`
- `Chronicle append <EventType>` to
  `cratis.chronicle.client.event_sequence.append`
- `Chronicle appendMany` to `cratis.chronicle.client.event_sequence.append_many`
- `Chronicle compensate <EventType>` to
  `cratis.chronicle.client.event_sequence.compensate`
- `Chronicle schedule append <EventType>` to
  `cratis.chronicle.client.event_sequence.schedule_append`
- `Chronicle observe <EventType>`, `Chronicle observe batch <method>` to
  `cratis.chronicle.client.reactor.handle`
- `Chronicle reduce <EventType>`, `Chronicle reduce batch <method>` to
  `cratis.chronicle.client.reducer.handle`

The event type is now an attribute instead of part of the span name. Appends are
now Client spans and observations Consumer spans; they were all Internal.

The old attributes are still emitted next to the new ones in this release, and
are removed in the next minor release. Old attribute to new attribute:

- `chronicle.event_type` to `cratis.event_type.id`
- `chronicle.event_sequence_id` to `cratis.event_sequence.id`
- `chronicle.event_store` to `cratis.event_store.name`
- `chronicle.namespace` to `cratis.event_store.namespace`
- `chronicle.observer_id` to `cratis.observer.id`
- `chronicle.sequence_number` to `cratis.event_sequence.number`
- `chronicle.event_count` to `cratis.event.count`
- `chronicle.is_replay` to `cratis.replay`

**Privacy.** Independently of the renaming, `chronicle.event_source_id` is no
longer recorded and neither are exception messages: a failed span has no status
description, and carries the exception type only. Queries on
`chronicle.event_source_id` no longer match; use `cratis.correlation_id`.

`ChronicleTraces` is kept, and its `INSTRUMENTATION_NAME` and attribute-key
constants are deprecated in favour of `WellKnownTelemetryNames`.

## Adding your own

`IReactorMiddleware` wraps every reactor handler invocation, which is where
application-specific instrumentation belongs rather than inside the reactors.
See [Artifact Registration](artifact-registration.md#reactor-middlewares).
