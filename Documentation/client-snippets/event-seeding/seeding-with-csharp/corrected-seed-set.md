```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder

suspend fun registerCorrectedSeedSet(eventStore: IEventStore) {
    // Each seed call starts with a fresh builder and uses the existing store connection.
    eventStore.seeding.seed(object : ICanSeedEvents {
        override fun seed(builder: IEventSeedingBuilder) {
            builder.forEventSource(
                "user-123",
                listOf(EvtSeedingUserRegistered("john@example.com", "John Doe"))
            )
        }
    })
}
```
