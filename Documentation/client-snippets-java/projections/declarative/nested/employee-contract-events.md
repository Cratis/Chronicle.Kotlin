```java title="Employee contract events"
import io.cratis.chronicle.events.EventType;

import java.time.LocalDate;

@EventType
record EmployeeHired(String name, String department) {}

@EventType
record ContractStarted(
    String contractId,
    LocalDate startDate,
    LocalDate endDate,
    String type
) {}

@EventType
record ContractExtended(LocalDate newEndDate) {}

@EventType
record ContractEnded() {}
```
