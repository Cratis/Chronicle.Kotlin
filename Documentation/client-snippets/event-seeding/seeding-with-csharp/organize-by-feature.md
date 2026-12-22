```kotlin
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.Seeder

@Seeder
class EvtSeedingUserFeatureSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventType(
            UserRegistered::class,
            "test-user-1",
            listOf(UserRegistered("test1@example.com", "Test User 1"))
        )
    }
}

@Seeder
class EvtSeedingOrderFeatureSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventType(
            OrderPlaced::class,
            "test-order-1",
            listOf(OrderPlaced("test-user-1", 100.00))
        )
    }
}
```
