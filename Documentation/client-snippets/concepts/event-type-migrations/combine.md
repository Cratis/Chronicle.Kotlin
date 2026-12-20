```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "shipping-address-recorded", generation = 2)
data class ShippingAddressRecorded(val formattedAddress: String)

@EventType(id = "shipping-address-recorded", generation = 1)
data class ShippingAddressRecordedV1(val street: String, val city: String)

class MigrationsCombineShippingAddressRecordedMigration :
    EventTypeMigration<ShippingAddressRecorded, ShippingAddressRecordedV1>(
        ShippingAddressRecorded::class,
        ShippingAddressRecordedV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<ShippingAddressRecorded, ShippingAddressRecordedV1>) {
        // Joins with space separator
        builder.combine(
            ShippingAddressRecorded::formattedAddress,
            " ",
            ShippingAddressRecordedV1::street,
            ShippingAddressRecordedV1::city
        )
    }

    override fun downcast(builder: EventTypeMigrationBuilder<ShippingAddressRecordedV1, ShippingAddressRecorded>) {
        builder
            .split(ShippingAddressRecordedV1::street, ShippingAddressRecorded::formattedAddress, " ", 0)
            .split(ShippingAddressRecordedV1::city, ShippingAddressRecorded::formattedAddress, " ", 1)
    }
}
```
