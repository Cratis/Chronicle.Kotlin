```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.math.BigDecimal

@EventType
data class AccountOpened(val number: String)

@EventType
data class MoneyDeposited(val amount: BigDecimal)

@EventType
data class MoneyWithdrawn(val amount: BigDecimal)

data class DecFunctionsAccount(val number: String = "", val balance: BigDecimal = BigDecimal.ZERO)

class DecFunctionsAccountProjection : IProjectionFor<DecFunctionsAccount> {
    override fun define(builder: IProjectionBuilderFor<DecFunctionsAccount>) {
        builder
            .autoMap()
            .from(AccountOpened::class)
            .from(MoneyDeposited::class) {
                it.add(DecFunctionsAccount::balance).with("amount")
            }
            .from(MoneyWithdrawn::class) {
                it.subtract(DecFunctionsAccount::balance).with("amount")
            }
    }
}
```
