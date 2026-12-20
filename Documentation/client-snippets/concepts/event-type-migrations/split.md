```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "person-registered", generation = 2)
data class PersonRegistered(val firstName: String, val lastName: String)

@EventType(id = "person-registered", generation = 1)
data class PersonRegisteredV1(val fullName: String)

class MigrationsSplitPersonRegisteredMigration :
    EventTypeMigration<PersonRegistered, PersonRegisteredV1>(
        PersonRegistered::class,
        PersonRegisteredV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<PersonRegistered, PersonRegisteredV1>) {
        builder
            .split(PersonRegistered::firstName, PersonRegisteredV1::fullName, " ", 0) // Gets first part
            .split(PersonRegistered::lastName, PersonRegisteredV1::fullName, " ", 1) // Gets second part
    }

    override fun downcast(builder: EventTypeMigrationBuilder<PersonRegisteredV1, PersonRegistered>) {
        builder.combine(PersonRegisteredV1::fullName, " ", PersonRegistered::firstName, PersonRegistered::lastName)
    }
}
```
