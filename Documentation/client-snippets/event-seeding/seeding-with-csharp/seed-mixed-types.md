```kotlin
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.Seeder

@Seeder
class EvtSeedingMixedTypesSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventSource(
            "user-123",
            listOf(
                UserRegistered("john@example.com", "John"),
                EmailVerified("john@example.com"),
                ProfileUpdated("John Doe")
            )
        )
    }
}
```
