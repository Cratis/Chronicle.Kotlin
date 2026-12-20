```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record UserLoggedIn(String username) {}

@EventType
record UserPerformedAction(String username, String actionType) {}

class DecFunctionsUserActivity {
    public String username = "";
    public int loginCount = 0;
    public int actionCount = 0;
}

class DecFunctionsUserActivityProjection implements IProjectionFor<DecFunctionsUserActivity> {
    @Override
    public void define(IProjectionBuilderFor<DecFunctionsUserActivity> builder) {
        builder
            .autoMap()
            .from(UserLoggedIn.class, fb -> {
                fb.count("loginCount");
            })
            .from(UserPerformedAction.class, fb -> {
                fb.count("actionCount");
            });
    }
}
```
