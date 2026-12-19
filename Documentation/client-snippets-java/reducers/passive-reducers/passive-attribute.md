```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.Passive;
import io.cratis.chronicle.readModels.ReadModel;

import java.math.BigDecimal;
import java.time.Instant;

@EventType
record PassiveAttributeTransactionCompleted(BigDecimal amount) {}

@ReadModel
@Passive
record PassiveAttributeAdHocReport(BigDecimal totalRevenue, int transactionCount, Instant generatedAt) {}

@Reducer
class PassiveAttributeAdHocReportReducer {
    PassiveAttributeAdHocReport completed(
            PassiveAttributeTransactionCompleted event,
            PassiveAttributeAdHocReport current,
            EventContext context) {
        var revenue = current == null ? BigDecimal.ZERO : current.totalRevenue();
        int count = current == null ? 0 : current.transactionCount();
        return new PassiveAttributeAdHocReport(revenue.add(event.amount()), count + 1, context.getOccurred());
    }
}
```
