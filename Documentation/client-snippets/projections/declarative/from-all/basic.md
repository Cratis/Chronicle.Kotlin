```kotlin title="Declarative FromAll"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class UserCreated(val name: String, val email: String)

@EventType
data class UserEmailChanged(val email: String)

data class UserProfileDeclarativeAll(
    val name: String = "",
    val email: String = "",
    val lastUpdated: String = ""
)

class UserProfileDeclarativeAllProjection : IProjectionFor<UserProfileDeclarativeAll> {
    override fun define(builder: IProjectionBuilderFor<UserProfileDeclarativeAll>) {
        builder
            .from(UserCreated::class)
            .from(UserEmailChanged::class)
            .fromAll { it.set(UserProfileDeclarativeAll::lastUpdated).toEventContextProperty("occurred") }
    }
}
```
