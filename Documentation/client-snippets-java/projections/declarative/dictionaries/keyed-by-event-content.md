```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.DictionaryKey;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import java.util.HashMap;
import java.util.Map;

@EventType
record DecDictionarySeriesAssigned(String slot, String seriesId) {}

@EventType
record DecDictionarySlotCleared(String slot) {}

class DecDictionarySchedule {
    public Map<String, String> seriesBySlot = new HashMap<>();
}

class DecDictionaryScheduleProjection implements IProjectionFor<DecDictionarySchedule> {
    @Override
    public void define(IProjectionBuilderFor<DecDictionarySchedule> builder) {
        builder
            .from(DecDictionarySeriesAssigned.class, fb ->
                fb.<String>set("seriesBySlot", DictionaryKey.fromEvent("slot")).toProperty("seriesId"))
            .from(DecDictionarySlotCleared.class, fb ->
                fb.removeKey("seriesBySlot", DictionaryKey.fromEvent("slot")));
    }
}
```
