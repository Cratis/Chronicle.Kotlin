```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.readModels.IReadModelReactor;
import io.cratis.chronicle.readModels.ReadModel;
import io.cratis.chronicle.readModels.ReadModelChangeset;
import io.cratis.chronicle.readModels.ReadModelReactors;
import kotlinx.coroutines.Job;

public class ReadModelReactorDependencies {
    @ReadModel
    public record Account(String id) {}

    public interface AccountNotifications {
        void notify(String accountId);
    }

    public interface AccountAuditLog {
        void record(String accountId, long sequenceNumber);
    }

    public static class AccountAuditor implements IReadModelReactor {
        private final AccountNotifications notifications;
        private final AccountAuditLog audit;

        public AccountAuditor(AccountNotifications notifications, AccountAuditLog audit) {
            this.notifications = notifications;
            this.audit = audit;
        }

        public void modified(Account account, ReadModelChangeset<Account> change) {
            audit.record(account.id(), change.getEventSequenceNumber());
            notifications.notify(account.id());
        }
    }

    // Supply collaborators when registering the reactor; the handler receives the model and changeset.
    public static Job register(IEventStore store, AccountNotifications notifications, AccountAuditLog audit) {
        return new ReadModelReactors(store.getReadModels(), store.getEventLog())
            .register(new AccountAuditor(notifications, audit));
    }
}
```
