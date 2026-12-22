```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record AccountOpened(String name, double balance) {}

class IndexAutoMapAccountInfo {
    public String name = "";
    public double balance = 0;
}

class IndexAutoMapAccountProjection implements IProjectionFor<IndexAutoMapAccountInfo> {
    @Override
    public void define(IProjectionBuilderFor<IndexAutoMapAccountInfo> builder) {
        // No configure block — matching properties are mapped automatically.
        builder.from(AccountOpened.class);
    }
}
```
