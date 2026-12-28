```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class JoinAuditOrderPlaced(val productId: String)

@EventType
data class JoinAuditProductRenamed(val name: String)

data class JoinAuditOrder(
    val productId: String = "",
    val productName: String = "",
    val productRenamedAt: String = ""
)

class JoinAuditOrderProjection : IProjectionFor<JoinAuditOrder> {
    override fun define(builder: IProjectionBuilderFor<JoinAuditOrder>) {
        builder
            .from(JoinAuditOrderPlaced::class)
            .join(JoinAuditProductRenamed::class) { join ->
                join.on(JoinAuditOrder::productId)
                join.set(JoinAuditOrder::productName).toProperty("name")
                join.set(JoinAuditOrder::productRenamedAt).toEventContextProperty("occurred")
            }
    }
}
```
