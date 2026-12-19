```java title="Re-enable AutoMap for children"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.time.Instant;
import java.util.List;

@EventType
record AutoMapTeamFormed(String teamName) {}

@EventType
record AutoMapMemberJoinedTeam(String memberId, String displayName) {}

record AutoMapTeamMember(String memberId, String displayName) {}

record AutoMapTeam(String name, Instant createdAt, List<AutoMapTeamMember> members) {}

class AutoMapTeamProjection implements IProjectionFor<AutoMapTeam> {
    @Override
    public void define(IProjectionBuilderFor<AutoMapTeam> builder) {
        builder
            .noAutoMap()
            .from(AutoMapTeamFormed.class, formed -> {
                formed.set("name").toProperty("teamName");
                formed.set("createdAt").toEventContextProperty("occurred");
            })
            // Fluent child collections still auto-map their own properties.
            .children("members", AutoMapTeamMember.class, members -> {
                members.identifiedBy("memberId")
                    .from(AutoMapMemberJoinedTeam.class, joined -> joined.usingKey("memberId"));
            });
    }
}
```
