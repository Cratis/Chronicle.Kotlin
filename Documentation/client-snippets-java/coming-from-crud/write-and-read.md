```java
import io.cratis.chronicle.java.BlockingEventStore;

import java.util.Optional;

class CrudComparisonCustomerAddressUpdater {
    static Optional<CrudComparisonCustomerCard> changeAddress(
            BlockingEventStore eventStore, String customerId, String newAddress) {
        var result = eventStore.getEventLog().append(customerId, new CrudComparisonAddressChanged(newAddress));
        if (!result.isSuccess()) {
            throw new IllegalStateException("The address change was not appended.");
        }

        // The projection may not have caught up with this append yet.
        return Optional.ofNullable(eventStore.getReadModels().getInstanceByKey(
            CrudComparisonCustomerCard.class, customerId));
    }
}
```
