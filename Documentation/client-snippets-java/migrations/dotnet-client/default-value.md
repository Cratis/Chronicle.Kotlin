```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "dotnet-client-task-created", generation = 2)
record TaskCreated(
        String title,
        String status,
        int retryCount,
        boolean enabled) {
}

@EventType(id = "dotnet-client-task-created", generation = 1)
record TaskCreatedV1(String title) {
}

class MigrationsDotnetClientDefaultValueTaskCreatedMigration
        extends EventTypeMigration<TaskCreated,
                                   TaskCreatedV1> {
    MigrationsDotnetClientDefaultValueTaskCreatedMigration() {
        super(TaskCreated.class,
              TaskCreatedV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<TaskCreated,
                                                 TaskCreatedV1> builder) {
        builder
            .defaultValue("status", "active")
            .defaultValue("retryCount", 0)
            .defaultValue("enabled", true);
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<TaskCreatedV1,
                                                   TaskCreated> builder) {
        // status, retryCount, and enabled did not exist in generation 1 - nothing to map back
    }
}
```
