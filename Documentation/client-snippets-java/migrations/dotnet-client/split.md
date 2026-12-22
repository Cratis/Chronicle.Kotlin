```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "dotnet-client-person-registered", generation = 2)
record PersonRegistered(String firstName, String lastName) {
}

@EventType(id = "dotnet-client-person-registered", generation = 1)
record PersonRegisteredV1(String fullName) {
}

class MigrationsDotnetClientSplitPersonRegisteredMigration
        extends EventTypeMigration<PersonRegistered,
                                   PersonRegisteredV1> {
    MigrationsDotnetClientSplitPersonRegisteredMigration() {
        super(PersonRegistered.class,
              PersonRegisteredV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<PersonRegistered,
                                                 PersonRegisteredV1> builder) {
        builder
            .split("firstName", "fullName", " ", 0)
            .split("lastName", "fullName", " ", 1);
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<PersonRegisteredV1,
                                                   PersonRegistered> builder) {
        builder.combine("fullName", " ", "firstName", "lastName");
    }
}
```
