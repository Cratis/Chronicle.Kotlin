```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.readModels.IReadModelReactor
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.readModels.ReadModelChangeset
import io.cratis.chronicle.readModels.ReadModelReactors

@ReadModel
data class ReadModelAuditAccount(val id: String)

interface ReadModelAuditNotifications {
    suspend fun notify(accountId: String)
}

interface ReadModelAuditLog {
    fun record(accountId: String, sequenceNumber: Long)
}

class ReadModelAccountAuditor(
    private val notifications: ReadModelAuditNotifications,
    private val audit: ReadModelAuditLog
) : IReadModelReactor {
    suspend fun modified(account: ReadModelAuditAccount, change: ReadModelChangeset<ReadModelAuditAccount>) {
        audit.record(account.id, change.eventSequenceNumber)
        notifications.notify(account.id)
    }
}

// Supply collaborators when registering the reactor; the handler receives the model and changeset.
fun registerReadModelAccountAuditor(
    store: IEventStore,
    notifications: ReadModelAuditNotifications,
    audit: ReadModelAuditLog
) = ReadModelReactors(store.readModels, store.eventLog).register(ReadModelAccountAuditor(notifications, audit))
```
