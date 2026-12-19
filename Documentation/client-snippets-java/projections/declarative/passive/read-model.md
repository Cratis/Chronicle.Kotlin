```java
import io.cratis.chronicle.readModels.Passive;

import java.time.Instant;

@Passive
record DecPassiveUserSummary(String name, String email, int loginCount, Instant lastLoginAt) {}
```
