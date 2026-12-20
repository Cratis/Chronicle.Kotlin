```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 3)
data class PersonRegistered(val email: String, val firstName: String, val lastName: String)

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 2)
data class PersonRegisteredV2(val email: String, val name: String)

@EventType(id = "dotnet-client-multi-gen-person-registered", generation = 1)
data class PersonRegisteredV1(val emailAddress: String, val name: String)

// Generation 1 -> 2: rename emailAddress to email
class MigrationsDotnetClientMultiGenPersonRegisteredV1ToV2 :
    EventTypeMigration<PersonRegisteredV2, PersonRegisteredV1>(
        PersonRegisteredV2::class,
        PersonRegisteredV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<PersonRegisteredV2, PersonRegisteredV1>) {
        builder.renamedFrom(PersonRegisteredV2::email, PersonRegisteredV1::emailAddress)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<PersonRegisteredV1, PersonRegisteredV2>) {
        builder.renamedFrom(PersonRegisteredV1::emailAddress, PersonRegisteredV2::email)
    }
}

// Generation 2 -> 3: split name into firstName / lastName
class MigrationsDotnetClientMultiGenPersonRegisteredV2ToV3 :
    EventTypeMigration<PersonRegistered, PersonRegisteredV2>(
        PersonRegistered::class,
        PersonRegisteredV2::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<PersonRegistered, PersonRegisteredV2>) {
        builder
            .split(PersonRegistered::firstName, PersonRegisteredV2::name, " ", 0)
            .split(PersonRegistered::lastName, PersonRegisteredV2::name, " ", 1)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<PersonRegisteredV2, PersonRegistered>) {
        builder.combine(
            PersonRegisteredV2::name,
            " ",
            PersonRegistered::firstName,
            PersonRegistered::lastName
        )
    }
}
```
