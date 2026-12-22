```java
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

class MigrationsDotnetClientAuthorRegisteredMigration
        extends EventTypeMigration<AuthorRegistered,
                                   AuthorRegisteredV1> {
    MigrationsDotnetClientAuthorRegisteredMigration() {
        super(AuthorRegistered.class, AuthorRegisteredV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<AuthorRegistered,
                                                 AuthorRegisteredV1> builder) {
        builder
            .split("firstName", "name", " ", 0)
            .split("lastName", "name", " ", 1);
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<AuthorRegisteredV1,
                                                   AuthorRegistered> builder) {
        builder.combine("name", " ", "firstName", "lastName");
    }
}
```
