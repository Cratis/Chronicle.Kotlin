```kotlin
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.Seeder

@Seeder
class EvtSeedingMultipleSameTypeSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventType(
            UserRegistered::class,
            "user-123",
            listOf(
                UserRegistered("john@example.com", "John"),
                UserRegistered("jane@example.com", "Jane")
            )
        )
    }
}
```
