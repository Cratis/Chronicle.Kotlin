```java
import io.cratis.chronicle.events.EventContext;

class RehearsalsSampleEventContext {
    String describe(EventContext context) {
        var branch = context.getBranch();
        var rehearsal = context.getRehearsal();
        if (branch != null) {
            return "branch " + branch.getName() + "/" + branch.getId();
        }
        if (rehearsal != null) {
            return "rehearsal " + rehearsal;
        }
        return "production";
    }
}
```
