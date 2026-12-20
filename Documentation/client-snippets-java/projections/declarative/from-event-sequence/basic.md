```java
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import io.cratis.chronicle.projections.Projection;

@Projection(eventSequence = "order-management")
class DecFromEventSequenceOrderProjection implements IProjectionFor<DecFromEventSequenceOrder> {
    @Override
    public void define(IProjectionBuilderFor<DecFromEventSequenceOrder> builder) {
        builder.from(OrderCreated.class);
        builder.from(OrderUpdated.class);
        builder.from(OrderShipped.class);
    }
}
```
