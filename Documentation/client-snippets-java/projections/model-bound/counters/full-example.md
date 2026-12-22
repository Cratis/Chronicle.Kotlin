```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.AddFrom;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.projections.SubtractFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.time.Instant;

// Events
@EventType
record UserLoggedIn(Instant timestamp) {}

@EventType
record UserLoggedOut(Instant timestamp) {}

@EventType
record PurchaseMade(double amount) {}

@EventType
record RefundIssued(double amount) {}

// Read Model
@ReadModel
@FromEvent(eventType = UserLoggedIn.class)
@FromEvent(eventType = UserLoggedOut.class)
@FromEvent(eventType = PurchaseMade.class)
@FromEvent(eventType = RefundIssued.class)
class MbCountersUserActivity {
    // Track login/logout counts
    @Count(eventType = UserLoggedIn.class)
    public int totalLogins = 0;

    @Count(eventType = UserLoggedOut.class)
    public int totalLogouts = 0;

    // Track active sessions
    @Increment(eventType = UserLoggedIn.class)
    @Decrement(eventType = UserLoggedOut.class)
    public int activeSessions = 0;

    // Track transaction counts
    @Count(eventType = PurchaseMade.class)
    public int purchaseCount = 0;

    @Count(eventType = RefundIssued.class)
    public int refundCount = 0;

    // Track transaction values
    @AddFrom(eventType = PurchaseMade.class, eventPropertyName = "amount")
    @SubtractFrom(eventType = RefundIssued.class, eventPropertyName = "amount")
    public double netSpent = 0.0;
}
```
