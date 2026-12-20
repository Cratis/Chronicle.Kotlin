```java title="AutoMap by convention"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record UserCreated(String name, String email) {}

@EventType
record UserRenamed(String name) {}

class AutoMapUser {
    public String name = "";
    public String email = "";
}

class AutoMapUserProjection implements IProjectionFor<AutoMapUser> {
    @Override
    public void define(IProjectionBuilderFor<AutoMapUser> builder) {
        builder.from(UserCreated.class);
        builder.from(UserRenamed.class);
    }
}
```
