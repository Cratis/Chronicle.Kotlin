```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "shipping-address-recorded", generation = 2)
record ShippingAddressRecorded(String formattedAddress) {
}

@EventType(id = "shipping-address-recorded", generation = 1)
record ShippingAddressRecordedV1(String street, String city) {
}

class MigrationsCombineShippingAddressRecordedMigration
        extends EventTypeMigration<ShippingAddressRecorded,
                                   ShippingAddressRecordedV1> {
    MigrationsCombineShippingAddressRecordedMigration() {
        super(ShippingAddressRecorded.class, ShippingAddressRecordedV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<ShippingAddressRecorded,
                                                 ShippingAddressRecordedV1> builder) {
        // Joins with space separator
        builder.combine("formattedAddress", " ", "street", "city");
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<ShippingAddressRecordedV1,
                                                   ShippingAddressRecorded> builder) {
        builder
            .split("street", "formattedAddress", " ", 0)
            .split("city", "formattedAddress", " ", 1);
    }
}
```
