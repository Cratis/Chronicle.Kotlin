```kotlin
import io.cratis.chronicle.concepts.EventSourceId
import java.util.UUID

data class BookId(val value: String) : EventSourceId {
    override fun value(): String = value

    companion object {
        fun newId() = BookId(UUID.randomUUID().toString())
    }
}
```
