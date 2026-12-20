```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.math.BigDecimal;

@EventType
record OrderPlaced(BigDecimal total) {}

record DecConstantKeyGlobalCounter(int totalOrders) {}

class DecConstantKeyGlobalCounterProjection implements IProjectionFor<DecConstantKeyGlobalCounter> {
    @Override
    public void define(IProjectionBuilderFor<DecConstantKeyGlobalCounter> builder) {
        builder.from(OrderPlaced.class, placed -> placed.usingConstantKey("global").count("totalOrders"));
    }
}
```
