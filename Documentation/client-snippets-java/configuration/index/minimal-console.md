```java
import io.cratis.chronicle.ChronicleOptions;
import io.cratis.chronicle.java.BlockingChronicleClient;

class MinimalConsole {
    void connect() {
        var client = BlockingChronicleClient.connect(ChronicleOptions.development());
        var eventStore = client.getEventStore("my-store", "Default");
        System.out.println("Connected to event store: " + eventStore.getName());
    }
}
```
