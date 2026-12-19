```kotlin title="Re-enable AutoMap for children"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class AutoMapTeamFormed(val teamName: String)

@EventType
data class AutoMapMemberJoinedTeam(val memberId: String, val displayName: String)

data class AutoMapTeamMember(val memberId: String, val displayName: String)
data class AutoMapTeam(val name: String, val createdAt: Instant, val members: List<AutoMapTeamMember>)

class AutoMapTeamProjection : IProjectionFor<AutoMapTeam> {
    override fun define(builder: IProjectionBuilderFor<AutoMapTeam>) {
        builder
            .noAutoMap()
            .from(AutoMapTeamFormed::class) {
                it.set(AutoMapTeam::name).toProperty("teamName")
                it.set(AutoMapTeam::createdAt).toEventContextProperty("occurred")
            }
            // Fluent child collections still auto-map their own properties.
            .children(AutoMapTeam::members, AutoMapTeamMember::class) { members ->
                members.identifiedBy("memberId")
                    .from(AutoMapMemberJoinedTeam::class) { it.usingKey("memberId") }
            }
    }
}
```
