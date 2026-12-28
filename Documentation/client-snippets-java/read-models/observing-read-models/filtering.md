```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.readModels.ReadModel;
import io.cratis.chronicle.java.ReadModelsJavaBridge;
import kotlinx.coroutines.Job;

@ReadModel
class ObservingFilteringOrder {
    private String status = "";

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

class ReadModelsObservingReadModelsFiltering {
    // Filtering happens client-side, on each changeset.
    Job subscribeToConfirmedOrders(EventStore store) {
        return ReadModelsJavaBridge.watch(store.getReadModels(), ObservingFilteringOrder.class, changeset -> {
            ObservingFilteringOrder order = changeset.getReadModel();
            if (changeset.getRemoved() || order == null || !"confirmed".equals(order.getStatus())) {
                return;
            }
            System.out.println("Confirmed: " + changeset.getModelKey());
        });
    }
}
```
