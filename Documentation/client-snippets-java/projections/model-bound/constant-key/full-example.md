```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.readModels.ReadModel;

// Events
@EventType
record ProductPurchased(String productId, double amount) {}

@EventType
record ProductReturned(String productId, double amount) {}

@EventType
record PageViewed(String pageUrl) {}

// Global read model
@ReadModel
@FromEvent(eventType = ProductPurchased.class)
@FromEvent(eventType = ProductReturned.class)
@FromEvent(eventType = PageViewed.class)
class MbConstantKeyStoreMetrics {
    @Count(eventType = ProductPurchased.class, constantKey = "store")
    public int totalPurchases = 0;

    @Count(eventType = ProductReturned.class, constantKey = "store")
    public int totalReturns = 0;

    @Increment(eventType = ProductPurchased.class, constantKey = "store")
    @Decrement(eventType = ProductReturned.class, constantKey = "store")
    public int netTransactions = 0;

    @Count(eventType = PageViewed.class, constantKey = "store")
    public int totalPageViews = 0;
}
```
