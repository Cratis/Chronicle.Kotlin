```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "dotnet-client-person-registered", generation = 2)
data class PersonRegistered(val firstName: String, val lastName: String)

@EventType(id = "dotnet-client-person-registered", generation = 1)
data class PersonRegisteredV1(val fullName: String)

class MigrationsDotnetClientSplitPersonRegisteredMigration :
    EventTypeMigration<PersonRegistered, PersonRegisteredV1>(
        PersonRegistered::class,
        PersonRegisteredV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<PersonRegistered, PersonRegisteredV1>) {
        builder
            .split(PersonRegistered::firstName, PersonRegisteredV1::fullName, " ", 0)
            .split(PersonRegistered::lastName, PersonRegisteredV1::fullName, " ", 1)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<PersonRegisteredV1, PersonRegistered>) {
        builder.combine(
            PersonRegisteredV1::fullName,
            " ",
            PersonRegistered::firstName,
            PersonRegistered::lastName
        )
    }
}
```
