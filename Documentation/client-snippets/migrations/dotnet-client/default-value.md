```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "dotnet-client-task-created", generation = 2)
data class TaskCreated(
    val title: String,
    val status: String,
    val retryCount: Int,
    val enabled: Boolean
)

@EventType(id = "dotnet-client-task-created", generation = 1)
data class TaskCreatedV1(val title: String)

class MigrationsDotnetClientDefaultValueTaskCreatedMigration :
    EventTypeMigration<TaskCreated, TaskCreatedV1>(
        TaskCreated::class,
        TaskCreatedV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<TaskCreated, TaskCreatedV1>) {
        builder
            .defaultValue(TaskCreated::status, "active")
            .defaultValue(TaskCreated::retryCount, 0)
            .defaultValue(TaskCreated::enabled, true)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<TaskCreatedV1, TaskCreated>) {
        // status, retryCount, and enabled did not exist in generation 1 - nothing to map back
    }
}
```
