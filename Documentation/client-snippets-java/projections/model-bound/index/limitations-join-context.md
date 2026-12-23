```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record JoinAuditOrderPlaced(String productId) {}

@EventType
record JoinAuditProductRenamed(String name) {}

class JoinAuditOrder {
    public String productId = "";
    public String productName = "";
    public String productRenamedAt = "";
}

class JoinAuditOrderProjection implements IProjectionFor<JoinAuditOrder> {
    @Override
    public void define(IProjectionBuilderFor<JoinAuditOrder> builder) {
        builder
            .from(JoinAuditOrderPlaced.class)
            .join(JoinAuditProductRenamed.class, join -> {
                join.on("productId");
                join.<String>set("productName").toProperty("name");
                join.<String>set("productRenamedAt").toEventContextProperty("occurred");
            });
    }
}
```
