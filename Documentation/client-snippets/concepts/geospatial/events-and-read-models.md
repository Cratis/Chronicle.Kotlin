```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.fundamentals.geospatial.LineString
import io.cratis.fundamentals.geospatial.Point
import io.cratis.fundamentals.geospatial.Polygon

@EventType
data class AssetLocationUpdated(val location: Point)

@EventType
data class RouteCreated(val path: LineString)

@EventType
data class ZoneEstablished(val boundaries: Polygon)

data class GeospatialAssetReadModel(val id: String, val location: Point)
data class GeospatialRouteReadModel(val id: String, val path: LineString)
data class GeospatialZoneReadModel(val id: String, val boundaries: Polygon)
```
