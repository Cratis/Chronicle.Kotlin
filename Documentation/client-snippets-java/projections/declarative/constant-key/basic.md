```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.math.BigDecimal;

@EventType
record DecConstantKeyOrderPlaced(BigDecimal total) {}

record DecConstantKeyGlobalCounter(int totalOrders) {}

class DecConstantKeyGlobalCounterProjection implements IProjectionFor<DecConstantKeyGlobalCounter> {
    @Override
    public void define(IProjectionBuilderFor<DecConstantKeyGlobalCounter> builder) {
        builder.from(DecConstantKeyOrderPlaced.class, placed -> placed.usingConstantKey("global").count("totalOrders"));
    }
}
```
