```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.Passive
import io.cratis.chronicle.readModels.ReadModel
import java.math.BigDecimal
import java.time.Instant

@EventType
data class PassiveAttributeTransactionCompleted(val amount: BigDecimal)

@ReadModel
@Passive
data class PassiveAttributeAdHocReport(val totalRevenue: BigDecimal, val transactionCount: Int, val generatedAt: Instant)

@Reducer
class PassiveAttributeAdHocReportReducer {
    fun completed(
        event: PassiveAttributeTransactionCompleted,
        current: PassiveAttributeAdHocReport?,
        context: EventContext
    ) = PassiveAttributeAdHocReport(
        (current?.totalRevenue ?: BigDecimal.ZERO) + event.amount,
        (current?.transactionCount ?: 0) + 1,
        context.occurred
    )
}
```
