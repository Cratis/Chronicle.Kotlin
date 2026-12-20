```kotlin
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

class MigrationsDotnetClientAuthorRegisteredMigration :
    EventTypeMigration<AuthorRegistered, AuthorRegisteredV1>(
        AuthorRegistered::class,
        AuthorRegisteredV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<AuthorRegistered, AuthorRegisteredV1>) {
        builder
            .split(AuthorRegistered::firstName, AuthorRegisteredV1::name, " ", 0)
            .split(AuthorRegistered::lastName, AuthorRegisteredV1::name, " ", 1)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<AuthorRegisteredV1, AuthorRegistered>) {
        builder.combine(
            AuthorRegisteredV1::name,
            " ",
            AuthorRegistered::firstName,
            AuthorRegistered::lastName
        )
    }
}
```
