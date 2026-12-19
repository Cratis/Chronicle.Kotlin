```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class DecConstantKeyUserJoined(val userId: String, val userName: String)

data class DecConstantKeyTeamMember(val userId: String, val name: String)
data class DecConstantKeyTeam(val members: List<DecConstantKeyTeamMember>)

class DecConstantKeyTeamActivityProjection : IProjectionFor<DecConstantKeyTeam> {
    override fun define(builder: IProjectionBuilderFor<DecConstantKeyTeam>) {
        builder.children(DecConstantKeyTeam::members, DecConstantKeyTeamMember::class) { members ->
            members.identifiedBy("userId").from(DecConstantKeyUserJoined::class) { joined ->
                joined.usingParentKey("\$value(main-team)").usingKey("userId")
                joined.set(DecConstantKeyTeamMember::name).toProperty("userName")
            }
        }
    }
}
```
