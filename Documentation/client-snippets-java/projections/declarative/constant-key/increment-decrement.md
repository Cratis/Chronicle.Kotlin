```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record UserRegistered(String name) {}

@EventType
record UserLoggedIn() {}

@EventType
record UserLoggedOut() {}

class DecConstantKeySiteStatistics {
    public int totalUsers = 0;
    public int activeSessions = 0;
}

class DecConstantKeySiteStatisticsProjection implements IProjectionFor<DecConstantKeySiteStatistics> {
    @Override
    public void define(IProjectionBuilderFor<DecConstantKeySiteStatistics> builder) {
        builder
            .from(UserRegistered.class, fb -> {
                fb.usingConstantKey("site");
                fb.count("totalUsers");
            })
            .from(UserLoggedIn.class, fb -> {
                fb.usingConstantKey("site");
                fb.increment("activeSessions");
            })
            .from(UserLoggedOut.class, fb -> {
                fb.usingConstantKey("site");
                fb.decrement("activeSessions");
            });
    }
}
```
