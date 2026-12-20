```java
import io.cratis.chronicle.observation.Reactor;

@Reactor(id = "order-notifications")
class NamedOrderNotificationsReactor {
    void placed(OrderPlaced event) {
        // Perform the side effect.
    }
}
```
