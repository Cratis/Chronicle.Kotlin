```kotlin
import io.cratis.chronicle.readModels.Passive
import java.time.Instant

@Passive
data class DecPassiveUserSummary(val name: String, val email: String, val loginCount: Int, val lastLoginAt: Instant?)
```
