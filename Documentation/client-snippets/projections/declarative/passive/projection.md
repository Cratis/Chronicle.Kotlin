```kotlin
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

class DecPassiveUserSummaryProjection : IProjectionFor<DecPassiveUserSummary> {
    override fun define(builder: IProjectionBuilderFor<DecPassiveUserSummary>) {
        builder
            .from(UserCreated::class)
            .from(UserUpdated::class)
    }
}
```
