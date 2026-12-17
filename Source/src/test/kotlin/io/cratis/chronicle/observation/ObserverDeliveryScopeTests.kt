// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.observation.Batches.event
import io.cratis.chronicle.observation.Batches.page
import io.cratis.chronicle.observation.Batches.partition
import io.mockk.mockk
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Every reactor handler invocation (per event and per batch) and every reducer fold runs in the coroutine context the
 * registered observer delivery scopes contribute, told which event store, namespace and observer the delivery is for.
 */
class ObserverDeliveryScopeTests {
    class Ambient(val value: String) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<Ambient>
    }

    class PerEventReactor {
        val seen = mutableListOf<String?>()

        suspend fun opened(@Suppress("UNUSED_PARAMETER") event: AccountOpened) {
            seen += currentCoroutineContext()[Ambient]?.value
        }
    }

    class BatchReactor {
        val seen = mutableListOf<String?>()

        @Observes(MoneyDeposited::class)
        suspend fun deposited(@Suppress("UNUSED_PARAMETER") batch: EventBatch) {
            seen += currentCoroutineContext()[Ambient]?.value
        }
    }

    class Reducer {
        val seen = mutableListOf<String?>()

        suspend fun opened(event: AccountOpened, @Suppress("UNUSED_PARAMETER") current: AccountBalance?): AccountBalance {
            seen += currentCoroutineContext()[Ambient]?.value
            return AccountBalance(event.owner, 0)
        }
    }

    private val told = mutableListOf<ObserverDeliveryContext>()
    private val scope = IObserverDeliveryScope { context ->
        told += context
        Ambient(context.namespace)
    }

    private fun delivery(kind: ObserverDeliveryKind, type: Class<*>, scopes: List<IObserverDeliveryScope> = listOf(scope)) =
        ObserverDelivery(scopes, ObserverDeliveryContext("store", "acme~staging", "observer", kind, type))

    private fun reactorDispatch(reactor: Any, delivery: ObserverDelivery) = ReactorEventDispatch(
        ReactorRegistration.from(reactor::class),
        reactor,
        ReactorMiddlewares.none,
        ReactorMethodArguments.contextOnly,
        ReactorSideEffects(mockk<IEventLog>()),
        delivery = delivery
    )

    @Test
    fun `a per-event reactor handler runs in the context of the delivery scopes`() {
        val reactor = PerEventReactor()
        val page = page(partition("a", event(1, "a", AccountOpened("ann")), event(2, "a", AccountOpened("bob"))))
        runBlocking { reactorDispatch(reactor, delivery(ObserverDeliveryKind.REACTOR, PerEventReactor::class.java)).observe(page, Batches.contextFor(page)) }

        assertEquals(listOf("acme~staging", "acme~staging"), reactor.seen)
        assertEquals(ObserverDeliveryContext("store", "acme~staging", "observer", ObserverDeliveryKind.REACTOR, PerEventReactor::class.java), told.first())
    }

    @Test
    fun `a reactor batch method runs in the context of the delivery scopes`() {
        val reactor = BatchReactor()
        val page = page(partition("a", event(1, "a", MoneyDeposited(1)), event(2, "a", MoneyDeposited(2))))
        runBlocking { reactorDispatch(reactor, delivery(ObserverDeliveryKind.REACTOR, BatchReactor::class.java)).observe(page, Batches.contextFor(page)) }

        assertEquals(listOf("acme~staging"), reactor.seen)
    }

    @Test
    fun `a reducer fold runs in the context of the delivery scopes`() {
        val reducer = Reducer()
        val registration = ReducerRegistration.from(Reducer::class)
        val page = page(partition("a", event(1, "a", AccountOpened("ann"))), partition("b", event(2, "b", AccountOpened("bob"))))
        runBlocking {
            ReducerEventDispatch(registration, ReducerFold(registration, reducer), delivery(ObserverDeliveryKind.REDUCER, Reducer::class.java))
                .observe(page, Batches.contextFor(page))
        }

        assertEquals(listOf("acme~staging", "acme~staging"), reducer.seen)
        assertTrue(told.all { it.kind == ObserverDeliveryKind.REDUCER })
    }

    @Test
    fun `later scopes win for the same key and an empty contribution changes nothing`() {
        val reactor = PerEventReactor()
        val page = page(partition("a", event(1, "a", AccountOpened("ann"))))
        val scopes = listOf(scope, IObserverDeliveryScope { Ambient("later") }, IObserverDeliveryScope { EmptyCoroutineContext })
        runBlocking { reactorDispatch(reactor, delivery(ObserverDeliveryKind.REACTOR, PerEventReactor::class.java, scopes)).observe(page, Batches.contextFor(page)) }

        assertEquals(listOf("later"), reactor.seen)
    }

    @Test
    fun `a scope that throws fails the partition like a failing handler`() {
        val reactor = PerEventReactor()
        val page = page(partition("a", event(1, "a", AccountOpened("ann"))))
        val failing = listOf(IObserverDeliveryScope { throw IllegalStateException("scope failed") })
        val outcomes = runBlocking {
            reactorDispatch(reactor, delivery(ObserverDeliveryKind.REACTOR, PerEventReactor::class.java, failing)).observe(page, Batches.contextFor(page))
        }

        assertEquals(PartitionState.Failed, outcomes.single().state)
        assertEquals(listOf("scope failed"), outcomes.single().messages)
        assertTrue(reactor.seen.isEmpty())
    }

    @Test
    fun `a scope that throws for a reducer fold fails that partition and the others are still reduced`() {
        val reducer = Reducer()
        val registration = ReducerRegistration.from(Reducer::class)
        val page = page(partition("a", event(1, "a", AccountOpened("ann"))), partition("b", event(2, "b", AccountOpened("bob"))))
        val entered = AtomicInteger()
        val failsOnce = listOf(IObserverDeliveryScope { if (entered.getAndIncrement() == 0) throw IllegalStateException("scope failed") else EmptyCoroutineContext })
        val outcomes = runBlocking {
            ReducerEventDispatch(registration, ReducerFold(registration, reducer), delivery(ObserverDeliveryKind.REDUCER, Reducer::class.java, failsOnce))
                .observe(page, Batches.contextFor(page))
        }

        assertEquals(listOf("a", "b"), outcomes.map { it.partition })
        assertEquals(listOf(PartitionState.Failed, PartitionState.Success), outcomes.map { it.state }.sortedBy { it != PartitionState.Failed })
        assertEquals(listOf("scope failed"), outcomes.single { it.state == PartitionState.Failed }.messages)
        assertEquals(1, reducer.seen.size)
    }
}
