```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.readModels.ReadModel

// Events
@EventType
data class ProductPurchased(val productId: String, val amount: Double)

@EventType
data class ProductReturned(val productId: String, val amount: Double)

@EventType
data class PageViewed(val pageUrl: String)

// Global read model
@ReadModel
@FromEvent(ProductPurchased::class)
@FromEvent(ProductReturned::class)
@FromEvent(PageViewed::class)
data class MbConstantKeyStoreMetrics(
    @Count(ProductPurchased::class, constantKey = "store")
    val totalPurchases: Int = 0,

    @Count(ProductReturned::class, constantKey = "store")
    val totalReturns: Int = 0,

    @Increment(ProductPurchased::class, constantKey = "store")
    @Decrement(ProductReturned::class, constantKey = "store")
    val netTransactions: Int = 0,

    @Count(PageViewed::class, constantKey = "store")
    val totalPageViews: Int = 0
)
```
