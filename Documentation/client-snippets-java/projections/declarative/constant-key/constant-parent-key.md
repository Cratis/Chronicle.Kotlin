```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record DecConstantKeyUserJoined(String userId, String userName) {}

record DecConstantKeyTeamMember(String userId, String name) {}

record DecConstantKeyTeam(List<DecConstantKeyTeamMember> members) {}

class DecConstantKeyTeamActivityProjection implements IProjectionFor<DecConstantKeyTeam> {
    @Override
    public void define(IProjectionBuilderFor<DecConstantKeyTeam> builder) {
        builder.children("members", DecConstantKeyTeamMember.class, members -> {
            members.identifiedBy("userId").from(DecConstantKeyUserJoined.class, joined -> {
                joined.usingParentKey("$value(main-team)").usingKey("userId");
                joined.set("name").toProperty("userName");
            });
        });
    }
}
```
