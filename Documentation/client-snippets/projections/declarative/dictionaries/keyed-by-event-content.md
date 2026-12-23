```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.DictionaryKey
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class DecDictionarySeriesAssigned(val slot: String, val seriesId: String)

@EventType
data class DecDictionarySlotCleared(val slot: String)

data class DecDictionarySchedule(
    val seriesBySlot: Map<String, String>? = null
)

class DecDictionaryScheduleProjection : IProjectionFor<DecDictionarySchedule> {
    override fun define(builder: IProjectionBuilderFor<DecDictionarySchedule>) {
        builder
            .from(DecDictionarySeriesAssigned::class) {
                it.set<String>(DecDictionarySchedule::seriesBySlot, DictionaryKey.fromEvent("slot")).toProperty("seriesId")
            }
            .from(DecDictionarySlotCleared::class) {
                it.removeKey(DecDictionarySchedule::seriesBySlot, DictionaryKey.fromEvent("slot"))
            }
    }
}
```
