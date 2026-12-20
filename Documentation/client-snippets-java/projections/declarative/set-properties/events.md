```java
import io.cratis.chronicle.events.EventType;

record DecSetPropsCustomer(String name, String email) {}

@EventType
record AccountOpened(
    String number,
    DecSetPropsCustomer owner,
    String timestamp) {}

@EventType
record MoneyDeposited(
    double amount,
    String timestamp) {}
```
