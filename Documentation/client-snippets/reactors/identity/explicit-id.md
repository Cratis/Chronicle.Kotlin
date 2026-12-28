```kotlin
import io.cratis.chronicle.observation.Reactor

// For an already deployed reactor, use its existing stored observer id here.
@Reactor(id = "MyApp.Orders.SendWelcomeEmail")
class SendWelcomeEmail {
    // Keep the existing event handlers unchanged.
}
```
