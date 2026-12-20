```kotlin
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.Seeder

@Seeder
class EvtSeedingUserSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder
            .forEventType(
                UserRegistered::class,
                "user-123",
                listOf(UserRegistered("john@example.com", "John"))
            )
            .forEventSource(
                "user-456",
                listOf(
                    UserRegistered("jane@example.com", "Jane"),
                    EmailVerified("jane@example.com")
                )
            )
    }
}
```
