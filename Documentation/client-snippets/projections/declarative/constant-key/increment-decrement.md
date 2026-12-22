```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class UserRegistered(val name: String)

@EventType
data class UserLoggedIn(val placeholder: Boolean = true)

@EventType
data class UserLoggedOut(val placeholder: Boolean = true)

data class DecConstantKeySiteStatistics(
    val totalUsers: Int = 0,
    val activeSessions: Int = 0
)

class DecConstantKeySiteStatisticsProjection : IProjectionFor<DecConstantKeySiteStatistics> {
    override fun define(builder: IProjectionBuilderFor<DecConstantKeySiteStatistics>) {
        builder
            .from(UserRegistered::class) {
                it.usingConstantKey("site")
                it.count(DecConstantKeySiteStatistics::totalUsers)
            }
            .from(UserLoggedIn::class) {
                it.usingConstantKey("site")
                it.increment(DecConstantKeySiteStatistics::activeSessions)
            }
            .from(UserLoggedOut::class) {
                it.usingConstantKey("site")
                it.decrement(DecConstantKeySiteStatistics::activeSessions)
            }
    }
}
```
