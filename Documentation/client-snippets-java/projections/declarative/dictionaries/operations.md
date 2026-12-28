```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.CausedByProperty;
import io.cratis.chronicle.projections.DictionaryKey;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import java.util.HashMap;
import java.util.Map;

@EventType
record DecDictionaryItemSold(String category, int quantity) {}

class DecDictionarySales {
    public Map<String, Integer> salesByCategory = new HashMap<>();
    public Map<String, Integer> salesByUser = new HashMap<>();
    public Map<String, String> firstSaleByCategory = new HashMap<>();
}

class DecDictionarySalesProjection implements IProjectionFor<DecDictionarySales> {
    @Override
    public void define(IProjectionBuilderFor<DecDictionarySales> builder) {
        builder.from(DecDictionaryItemSold.class, fb -> {
            fb.increment("salesByCategory", DictionaryKey.fromEvent("category"));
            fb.count("salesByUser", DictionaryKey.fromCausedBy(CausedByProperty.SUBJECT));
            fb.<String>setOnce("firstSaleByCategory", DictionaryKey.fromEvent("category")).toEventContextProperty("occurred");
        });
    }
}
```
