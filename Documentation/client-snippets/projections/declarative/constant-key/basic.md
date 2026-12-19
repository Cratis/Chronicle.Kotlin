```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.math.BigDecimal

@EventType
data class DecConstantKeyOrderPlaced(val total: BigDecimal)

data class DecConstantKeyGlobalCounter(val totalOrders: Int = 0)

class DecConstantKeyGlobalCounterProjection : IProjectionFor<DecConstantKeyGlobalCounter> {
    override fun define(builder: IProjectionBuilderFor<DecConstantKeyGlobalCounter>) {
        builder.from(DecConstantKeyOrderPlaced::class) {
            it.usingConstantKey("global").count(DecConstantKeyGlobalCounter::totalOrders)
        }
    }
}
```
