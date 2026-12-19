```kotlin
import java.util.UUID

object EventSourceIdConversionExamples {
    // The event log accepts a String: convert a UUID for an aggregate-style ID.
    fun fromUuid(uuid: UUID): String = uuid.toString()

    // A natural key is already a valid string ID.
    fun fromString(): String = "order-42"

    fun generated(): String = UUID.randomUUID().toString()
}
```
