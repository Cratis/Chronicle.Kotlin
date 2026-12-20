```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "author-registered", generation = 2)
record AuthorRegistered(String firstName, String lastName) {
}

@EventType(id = "author-registered", generation = 1)
record AuthorRegisteredV1(String name) {
}

class MigrationsAuthorRegisteredMigration
        extends EventTypeMigration<AuthorRegistered, AuthorRegisteredV1> {
    MigrationsAuthorRegisteredMigration() {
        super(AuthorRegistered.class, AuthorRegisteredV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<AuthorRegistered, AuthorRegisteredV1> builder) {
        builder
            .split("firstName", "name", " ", 0)
            .split("lastName", "name", " ", 1);
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<AuthorRegisteredV1, AuthorRegistered> builder) {
        builder.combine("name", " ", "firstName", "lastName");
    }
}
```
