```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.math.BigDecimal;

@EventType
record AccountOpened(String number) {}

@EventType
record MoneyDeposited(BigDecimal amount) {}

@EventType
record MoneyWithdrawn(BigDecimal amount) {}

class DecFunctionsAccount {
    public String number = "";
    public BigDecimal balance = BigDecimal.ZERO;
}

class DecFunctionsAccountProjection implements IProjectionFor<DecFunctionsAccount> {
    @Override
    public void define(IProjectionBuilderFor<DecFunctionsAccount> builder) {
        builder
            .autoMap()
            .from(AccountOpened.class)
            .from(MoneyDeposited.class, fb -> {
                fb.add("balance").with("amount");
            })
            .from(MoneyWithdrawn.class, fb -> {
                fb.subtract("balance").with("amount");
            });
    }
}
```
