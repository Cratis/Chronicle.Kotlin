```java
import io.cratis.chronicle.events.EventType;

record ModelingEventsOrderId(String value) {}
record ModelingEventsMoney(double amount, String currency) {}

// Alternative model: a nullable discount means "sometimes there's a discount, sometimes not".
class WithNullableDiscount {
    @EventType
    record OrderPlaced(ModelingEventsOrderId id, ModelingEventsMoney total, ModelingEventsMoney discount) {}
}

// Two facts
@EventType
record OrderPlaced(ModelingEventsOrderId id, ModelingEventsMoney total) {}

@EventType
record DiscountApplied(ModelingEventsOrderId id, ModelingEventsMoney amount) {}
```
