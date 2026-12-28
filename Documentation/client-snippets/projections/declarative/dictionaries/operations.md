```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.CausedByProperty
import io.cratis.chronicle.projections.DictionaryKey
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class DecDictionaryItemSold(val category: String, val quantity: Int)

data class DecDictionarySales(
    val salesByCategory: Map<String, Int>? = null,
    val salesByUser: Map<String, Int>? = null,
    val firstSaleByCategory: Map<String, String>? = null
)

class DecDictionarySalesProjection : IProjectionFor<DecDictionarySales> {
    override fun define(builder: IProjectionBuilderFor<DecDictionarySales>) {
        builder.from(DecDictionaryItemSold::class) {
            it.increment(DecDictionarySales::salesByCategory, DictionaryKey.fromEvent("category"))
                .count(DecDictionarySales::salesByUser, DictionaryKey.fromCausedBy(CausedByProperty.SUBJECT))
                .setOnce<String>(DecDictionarySales::firstSaleByCategory, DictionaryKey.fromEvent("category")).toEventContextProperty("occurred")
        }
    }
}
```
