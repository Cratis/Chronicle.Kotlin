```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 3)
record PersonRegistered(String email, String firstName, String lastName) {
}

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 2)
record PersonRegisteredV2(String email, String name) {
}

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 1)
record PersonRegisteredV1(String emailAddress, String name) {
}

// Generation 1 -> 2: rename emailAddress to email
class MigrationsDotnetClientMultiGenPersonRegisteredV1ToV2
        extends EventTypeMigration<PersonRegisteredV2,
                                   PersonRegisteredV1> {
    MigrationsDotnetClientMultiGenPersonRegisteredV1ToV2() {
        super(PersonRegisteredV2.class,
              PersonRegisteredV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<PersonRegisteredV2,
                                                 PersonRegisteredV1> builder) {
        builder.renamedFrom("email", "emailAddress");
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<PersonRegisteredV1,
                                                   PersonRegisteredV2> builder) {
        builder.renamedFrom("emailAddress", "email");
    }
}

// Generation 2 -> 3: split name into firstName / lastName
class MigrationsDotnetClientMultiGenPersonRegisteredV2ToV3
        extends EventTypeMigration<PersonRegistered,
                                   PersonRegisteredV2> {
    MigrationsDotnetClientMultiGenPersonRegisteredV2ToV3() {
        super(PersonRegistered.class,
              PersonRegisteredV2.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<PersonRegistered,
                                                 PersonRegisteredV2> builder) {
        builder
            .split("firstName", "name", " ", 0)
            .split("lastName", "name", " ", 1);
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<PersonRegisteredV2,
                                                   PersonRegistered> builder) {
        builder.combine("name", " ", "firstName", "lastName");
    }
}
```
