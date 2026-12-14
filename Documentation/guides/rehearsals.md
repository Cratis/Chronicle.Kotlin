---
title: Rehearsals and branches
description: Register rehearsals, start and merge branches with a lease, and work in a rehearsal or branch from the Chronicle Kotlin and Java client.
---

A **rehearsal** is a stage inside the production deployment, with its own
isolated data: an integration against a partner's test system, or data you
do not want mixed with real data. The application declares it, and its
absence means production. A **branch** is a temporary copy of production or
of a rehearsal that application code starts at runtime, for a long-running
process or a simulation, and later merges or discards.

The concepts, the rules for names and how the kernel keeps the data are in
the shared [rehearsals documentation](/chronicle/rehearsals/). This page
covers the JVM client. It needs a kernel of version 19.239.0 or later.

## Registering a rehearsal

Register every rehearsal the application declares, with its merge setting.
Merging a rehearsal into production is off unless the application opts in:

<!-- validate: body needs=store -->

```kotlin
import io.cratis.chronicle.branches.RehearsalName

store.branches.registerRehearsal(RehearsalName("Staging"), allowMerge = false)
```

A rehearsal name starts with a letter and holds at most 32 letters, digits
and dashes. `Production` and `Main` are reserved, and names are compared
ignoring case. `RehearsalName` refuses any other name with
`InvalidRehearsalName`.

## Working in a rehearsal

`forRehearsal` opens the event store as seen from within the rehearsal.
Appends go to the rehearsal, and read models read the rehearsal's own
read models over production's. Given an event type:

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class RehearsalsGuidePriceChanged(val price: Int)
```

an append to the rehearsal's event log stays in the rehearsal:

<!-- validate: body needs=store -->

```kotlin
import io.cratis.chronicle.branches.RehearsalName

val staging = store.branches.forRehearsal(RehearsalName("Staging"))
staging.eventLog.append("product-1", RehearsalsGuidePriceChanged(120))
```

Reactors run in a rehearsal like they do in production. The event context
carries the rehearsal, so a reactor can use the rehearsal's configuration
instead of production's.

## Starting a branch

A branch needs a lease: how long it lives after it was started or last
renewed, and how long it stays, read-only, after the lease ran out. There
is no default and no upper limit. The name says what kind of work the
branch holds, and the id tells branches of the same kind apart:

<!-- validate: body needs=store -->

```kotlin
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import java.time.Duration
import java.util.UUID

val lease = BranchLease(duration = Duration.ofDays(2), gracePeriod = Duration.ofDays(7))
val branch = store.branches.start(
    BranchName("Simulation"),
    BranchId(UUID.randomUUID()),
    lease,
    tags = listOf("what-if"),
)
```

`eventLog.branch(name, id, lease, tags)` does the same from the event log.
Pass a `RehearsalName` before the lease to start a branch of a rehearsal
instead of production. A lease without a positive duration and grace period
is refused with `InvalidBranchLease` before the kernel is asked.

`branches.get(name, id)` returns a branch, or `null` when there is none.
`branches.getOpen(name)` returns the branches with a name that are active,
expiring or expired.

## Working in a branch

`getEventStore()` on a branch opens the event store as seen from within it.
The branch sees its origin as it was when the branch was started:

<!-- validate: body needs=store -->

```kotlin
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchName

val branch = store.branches.get(BranchName("Simulation"), BranchId("simulation-1"))
    ?: error("The simulation has ended")
val simulation = branch.getEventStore()
simulation.eventLog.append("product-1", RehearsalsGuidePriceChanged(120))
```

A branch is for trying things out without effects, so no reactor runs in
it unless it opts in for the name of the branch. Add `@RunsInBranch` once
for every branch name the reactor runs in:

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.branches.RunsInBranch
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class RehearsalsGuideQuoteRequested(val amount: Int)

@Reactor
@RunsInBranch("Simulation")
class RehearsalsGuideQuoteCalculator {
    fun quoteRequested(event: RehearsalsGuideQuoteRequested) {}
}
```

## Renewing, discarding and merging

A branch handle describes the branch as it was when you got it. `renew()`,
`discard()` and `merge()` return a handle that describes it afterwards:

- `renew()` renews the lease. It also makes an expired branch writable
  again within its grace period.
- `discard()` ends the branch on purpose.
- `merge()` appends the branch's events to its origin, with a reference to
  the event each came from, and ends the branch. Pass the sequence numbers
  of the events to merge, or nothing to merge every event. The merge is
  rejected as a whole when the origin changed an event source after the
  branch last saw it.

`branches.mergeRehearsal(rehearsal)` merges a rehearsal into production
and deletes it. Only a rehearsal registered with `allowMerge = true` can be
merged. Its next use starts it again, fresh and empty.

## Reading where an event was appended

`EventContext.rehearsal` is the rehearsal an event was appended in, or
`null` for production. `EventContext.branch` is the branch, with its name
and id, or `null` when the event was not appended in a branch:

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.events.EventContext

fun whereAppended(context: EventContext): String {
    val branch = context.branch
    val rehearsal = context.rehearsal
    return when {
        branch != null -> "branch ${branch.name}/${branch.id}"
        rehearsal != null -> "rehearsal $rehearsal"
        else -> "production"
    }
}
```

## Running deliveries in their rehearsal

Reactors and reducers receive the events of every namespace they observe,
rehearsals included. To give each delivery the ambient state of the
namespace its events come from, register an `IObserverDeliveryScope`. It is
told which event store, namespace and observer a delivery is for, and the
coroutine context it returns wraps every reactor handler and batch method,
with its middlewares and returned side effects, and every reducer fold:

<!-- validate: declarations -->

```kotlin
import io.cratis.chronicle.observation.IObserverDeliveryScope
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

class Stage(val namespace: String) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<Stage>
}

val stageScope = IObserverDeliveryScope { delivery ->
    Stage(delivery.namespace)
}
```

Pass the scopes to `ChronicleOptions.withObserverDeliveryScopes`; with the
Spring Boot starter, every `IObserverDeliveryScope` bean is registered, in
`@Order`. Contexts of several scopes are combined in order, so a later
scope wins for the same key. A scope that throws fails the delivery like a
failing handler. Arc uses this to run every reactor in the rehearsal of its
events.

## From Java

`BlockingEventStore.getBranches()` offers the same operations without
coroutines. A branch is a `BlockingBranch`, and `getEventStore()` and
`forRehearsal` return a `BlockingEventStore`. Given an event type:

<!-- validate: declarations -->

```java
@io.cratis.chronicle.events.EventType
record RehearsalsGuideJavaPriceChanged(int price) {}
```

a Java application starts a branch, appends to it and merges it:

<!-- validate: body needs=blockingStore -->

```java
var lease = new io.cratis.chronicle.branches.BranchLease(
    java.time.Duration.ofDays(2), java.time.Duration.ofDays(7));
var branch = store.getBranches().start(
    new io.cratis.chronicle.branches.BranchName("Simulation"),
    new io.cratis.chronicle.branches.BranchId(java.util.UUID.randomUUID()),
    lease);
branch.getEventStore().getEventLog().append("product-1", new RehearsalsGuideJavaPriceChanged(120));
branch.merge();
```

Repeat `@RunsInBranch(name = "Simulation")` on a Java reactor for every
branch name it runs in.
