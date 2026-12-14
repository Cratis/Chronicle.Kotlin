---
title: Scheduled appends
description: Schedule an event to be appended when it is due with scheduleAppend in the Chronicle Kotlin client, replace or cancel it by key, and read its state.
---

`scheduleAppend` makes Chronicle append an event when it is due. Chronicle
stores the intent durably and appends the event itself, so you write no timer,
poller or cron job, and nothing is lost when your application restarts or runs
on several instances. For the concept, see [Scheduled
appends](/chronicle/events/scheduled-appends/).

A schedule is stored intent, not a future event: nothing takes a sequence
number or reaches an observer until the event is due.

## Schedule an event

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.ScheduleAppendStatus
import io.cratis.chronicle.events.EventType
import java.time.Duration
import java.time.Instant

@EventType("trial-has-ended")
data class TrialHasEnded(val endsAt: String)

suspend fun grantTrialFor(store: IEventStore, vesselId: String, days: Long) {
    val endsAt = Instant.now().plus(Duration.ofDays(days))
    val result = store.eventLog.scheduleAppend(
        "trial:$vesselId", endsAt, vesselId, TrialHasEnded(endsAt.toString())
    )

    if (result.status == ScheduleAppendStatus.REJECTED) {
        println(result.errors.joinToString())
    }
}
```

The key names the intent and is unique in the event sequence; choose it from
the business meaning so that anything that needs to replace or cancel the
intent can build the same key.

Scheduling a key that is:

- new returns `SCHEDULED`, revision 1.
- pending with different content or due time returns `SCHEDULED`; the next
  revision replaces it.
- pending with the same content and due time returns `ALREADY_SCHEDULED` and
  changes nothing, so a retry is safe.
- being delivered right now returns `DELIVERING` and changes nothing; try again
  afterwards.
- delivered, cancelled or failed returns `SCHEDULED`, a new revision.

`ScheduleAppendOptions` carries the correlation, tags, subject, routing and
`occurred`; without `occurred` the event occurred when it was due. Chronicle
rejects an event it cannot hold: an unregistered type, content that does not
satisfy its schema, or personal or protected data, which it would hold
unprotected until the event is due. That is a `REJECTED` result with its
`errors`, not an exception.

## Cancel, and read

`cancelScheduledAppend(key)` cancels a pending schedule. A cancel and the
delivery cannot both win; a schedule that is being delivered or was delivered
is not cancelled, and the result's `status` says which. `result.isCancelled`
is true when the event is guaranteed never to be appended by the schedule.

`getScheduledAppend(key)` returns one schedule, or `null`, and
`getScheduledAppends(eventSourceId, state, limit)` returns the schedules of the
sequence, earliest due first. A schedule is `PENDING`, `DELIVERING`,
`DELIVERED`, `CANCELLED` or `FAILED`; a delivered one carries the sequence
number the event got.

## Scheduling together with an append

A command that records a fact and the moment it ends makes two changes that
belong together. As two calls they fail apart: scheduling first leaves a
schedule for a trial that never started when the append is refused, and
appending first leaves a trial that never ends when the process dies in
between. `appendManyWithSchedules` sends both in one append, and Chronicle
commits them in one transaction: the events and the schedules exist together or
not at all.

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported
import io.cratis.chronicle.eventSequences.ScheduledEvent
import io.cratis.chronicle.events.EventType
import java.time.Duration
import java.time.Instant

@EventType
data class TrialGrantedWithEnd(val days: Long)

@EventType
data class TrialExpiredWithEnd(val endsAt: String)

class TrialGrantService(private val store: IEventStore) {
    suspend fun grantTrialWithEnd(vesselId: String, days: Long): Boolean {
        val endsAt = Instant.now().plus(Duration.ofDays(days))
        val granted = EventForEventSourceId(vesselId, TrialGrantedWithEnd(days))
        val expired = EventForEventSourceId(
            vesselId,
            TrialExpiredWithEnd(endsAt.toString())
        )

        return try {
            // Both commit together, or neither does. The key comes from the
            // business meaning, so granting again replaces the pending end.
            val result = store.eventLog.appendManyWithSchedules(
                listOf(granted),
                listOf(ScheduledEvent("trial:$vesselId", endsAt, expired))
            )
            result.isSuccess
        } catch (e: ScheduledAppendsNotSupported) {
            // The connected kernel is too old; nothing was sent.
            false
        }
    }
}
```

`result.schedules` has one `ScheduleAppendResult` per schedule, in order. A
refused event (a constraint, a concurrency check), a refused schedule (an
invalid key, an unregistered type, personal or protected data) or a key that is
being delivered right now refuses the whole call: the result is not a success,
its `errors` start with `SchedulesRefused` or `SchedulesDelivering` (retry the
latter), and nothing is appended or scheduled. A key can appear once in an
append, and the append needs at least one event. Against a kernel that does not
also advertise `append-with-schedules` (Chronicle 19.245.0 or later) the call
throws `ScheduledAppendsNotSupported`, sends nothing, and never falls back to
two calls.

## What Chronicle appends

When the schedule is due Chronicle appends the event once, however delivery
repeats after a crash or failover, as the identity that scheduled it, with the
request's causation followed by a `ScheduledAppend` entry that names the key,
the revision and the due time. A delivery Chronicle cannot append is retried
with a growing delay and then stops as `FAILED` with its last error;
scheduling the key again replaces it, which is how you retry it.

## Requirements

Chronicle 19.244.0 or later, and 19.245.0 for `appendManyWithSchedules`.
Against an older kernel every call throws
`ScheduledAppendsNotSupported`, and nothing is sent; check
`eventLog.supportsScheduledAppends` first when an older kernel might be
connected. From Java use `BlockingEventStore.getEventLog()`.
