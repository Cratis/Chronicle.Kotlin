```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.BatchContext
import io.cratis.chronicle.observation.EventBatch
import io.cratis.chronicle.observation.Observes
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.testing.ReadModelScenario
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@EventType
data class SeatsAdded(val seats: Int)

@EventType
data class SeatsRemoved(val seats: Int)

@ReadModel
data class Venue(val seats: Int = 0)

@Reducer
class VenueReducer {
    @Observes(SeatsAdded::class)
    @Observes(SeatsRemoved::class)
    fun reduce(events: EventBatch, current: Venue?, context: BatchContext): Venue? =
        events.fold(current ?: Venue()) { venue, e ->
            when (val event = e.event) {
                is SeatsAdded -> venue.copy(seats = venue.seats + event.seats)
                is SeatsRemoved -> venue.copy(seats = venue.seats - event.seats)
                else -> venue
            }
        }
}

class WhenSeatsAreAddedAndRemovedTests {
    @Test
    fun `the events fold in one call`() = runBlocking {
        val scenario = ReadModelScenario<Venue>(VenueReducer())

        val instance = scenario.fold("venue-1", SeatsAdded(100), SeatsRemoved(20))

        assertEquals(80, instance!!.seats)
    }
}
```
