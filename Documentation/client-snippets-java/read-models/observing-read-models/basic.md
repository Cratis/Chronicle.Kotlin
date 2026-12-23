```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.readModels.ReadModel;
import io.cratis.chronicle.java.ReadModelsJavaBridge;
import kotlinx.coroutines.Job;

@ReadModel
class ObservingBasicOrder {
    private String status = "";

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

class ReadModelsObservingReadModelsBasic {
    // Cancel the returned job when the list is no longer needed.
    Job subscribeToOrders(EventStore store) {
        return ReadModelsJavaBridge.watch(store.getReadModels(), ObservingBasicOrder.class, changeset ->
            System.out.println("Changed: " + changeset.getModelKey()));
    }
}
```
