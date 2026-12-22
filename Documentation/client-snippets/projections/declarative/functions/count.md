```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class UserLoggedIn(val username: String)

@EventType
data class UserPerformedAction(val username: String, val actionType: String)

data class DecFunctionsUserActivity(
    val username: String = "",
    val loginCount: Int = 0,
    val actionCount: Int = 0
)

class DecFunctionsUserActivityProjection : IProjectionFor<DecFunctionsUserActivity> {
    override fun define(builder: IProjectionBuilderFor<DecFunctionsUserActivity>) {
        builder
            .autoMap()
            .from(UserLoggedIn::class) {
                it.count(DecFunctionsUserActivity::loginCount)
            }
            .from(UserPerformedAction::class) {
                it.count(DecFunctionsUserActivity::actionCount)
            }
    }
}
```
