```java
import io.cratis.chronicle.eventSequences.AppendedEventWithResult;
import io.cratis.chronicle.eventSequences.IEventSequence;

import java.util.List;
import java.util.function.Consumer;
import kotlin.Unit;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.CoroutineStart;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.Job;
import kotlinx.coroutines.JobKt;

final class AppendCollectionScope implements AutoCloseable {
    private final Job collector;

    AppendCollectionScope(IEventSequence log, Consumer<List<AppendedEventWithResult>> record) {
        var scope = CoroutineScopeKt.CoroutineScope(Dispatchers.getDefault());
        // Start collecting immediately: a hot flow does not replay appends made before subscription.
        collector = BuildersKt.launch(scope, EmptyCoroutineContext.INSTANCE, CoroutineStart.UNDISPATCHED,
            (ignored, continuation) -> log.getAppendOperations().collect((batch, emission) -> {
                record.accept(batch);
                return Unit.INSTANCE;
            }, continuation));
    }

    @Override
    public void close() throws InterruptedException {
        BuildersKt.<Unit>runBlocking(EmptyCoroutineContext.INSTANCE,
            (ignored, continuation) -> JobKt.cancelAndJoin(collector, continuation));
    }
}
```
