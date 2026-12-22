```kotlin title="AutoMap with explicit mappings"
// Requires io.cratis:chronicle 6.5.0 or later.
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class AccountOpened(val name: String, val email: String)

@EventType
data class AccountEmailChanged(val email: String)

data class AutoMapAccount(
    val name: String = "",
    val email: String = "",
    val status: String = "",
    val createdAt: String = ""
)

class AutoMapAccountProjection : IProjectionFor<AutoMapAccount> {
    override fun define(builder: IProjectionBuilderFor<AutoMapAccount>) {
        builder
            .from(AccountOpened::class) {
                it.set(AutoMapAccount::status).toValue("Active")
                it.set(AutoMapAccount::createdAt).toEventContextProperty("occurred")
            }
            .from(AccountEmailChanged::class)
    }
}
```
