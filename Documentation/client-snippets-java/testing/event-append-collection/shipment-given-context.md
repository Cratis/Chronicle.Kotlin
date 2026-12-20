```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.EventTypesServiceJavaBridge;
import io.cratis.chronicle.java.ReactorsServiceJavaBridge;
import io.cratis.chronicle.observation.ObserverInformation;
import io.cratis.chronicle.observation.ObserverRunningState;
import java.util.List;
import java.util.concurrent.TimeUnit;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.TimeoutKt;

class AppendCollectionShipmentContext {
    static void verify(IEventStore store) throws Exception {
        EventTypesServiceJavaBridge.register(store.getEventTypes(),
            AppendCollectionShipmentReactor.OrderPlaced.class,
            AppendCollectionShipmentReactor.ShipmentScheduled.class);
        var job = ReactorsServiceJavaBridge.register(store.getReactors(),
            new AppendCollectionShipmentReactor(store.getEventLog()));
        try {
            awaitActive(store, "AppendCollectionShipmentReactor");
            AppendCollectionShipmentSpec.assertShipmentAppend(store.getEventLog());
        } finally {
            job.cancel(null);
        }
    }

    static void awaitActive(IEventStore store, String observerId) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (true) {
            long remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
            if (remaining <= 0) throw new IllegalStateException("Observer did not become active: " + observerId);
            var observers = BuildersKt.<List<ObserverInformation>>runBlocking(EmptyCoroutineContext.INSTANCE,
                (scope, continuation) -> TimeoutKt.<List<ObserverInformation>>withTimeout(remaining,
                    (inner, read) -> store.getObservers().getAll(read), continuation));
            if (observers.stream().anyMatch(observer -> observer.getId().equals(observerId)
                && observer.getRunningState() == ObserverRunningState.Active)) return;
            Thread.sleep(Math.min(remaining, 50));
        }
    }
}
```
