```java
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

class DecPassiveUserSummaryProjection implements IProjectionFor<DecPassiveUserSummary> {
    @Override
    public void define(IProjectionBuilderFor<DecPassiveUserSummary> builder) {
        builder
            .from(DecPassiveUserCreated.class)
            .from(DecPassiveUserUpdated.class);
    }
}
```
