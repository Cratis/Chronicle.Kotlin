```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "dotnet-client-shipping-address-recorded", generation = 2)
record ShippingAddressRecorded(String fullAddress) {
}

@EventType(id = "dotnet-client-shipping-address-recorded", generation = 1)
record ShippingAddressRecordedV1(String street, String city) {
}

class MigrationsDotnetClientCombineShippingAddressRecordedMigration
        extends EventTypeMigration<ShippingAddressRecorded,
                                   ShippingAddressRecordedV1> {
    MigrationsDotnetClientCombineShippingAddressRecordedMigration() {
        super(ShippingAddressRecorded.class,
              ShippingAddressRecordedV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<ShippingAddressRecorded,
                                                 ShippingAddressRecordedV1> builder) {
        builder.combine("fullAddress", " ", "street", "city");
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<ShippingAddressRecordedV1,
                                                   ShippingAddressRecorded> builder) {
        builder
            .split("street", "fullAddress", " ", 0)
            .split("city", "fullAddress", " ", 1);
    }
}
```
