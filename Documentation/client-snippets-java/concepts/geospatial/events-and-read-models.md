```java
import io.cratis.chronicle.events.EventType;
import io.cratis.fundamentals.geospatial.LineString;
import io.cratis.fundamentals.geospatial.Point;
import io.cratis.fundamentals.geospatial.Polygon;

@EventType
record AssetLocationUpdated(Point location) {}

@EventType
record RouteCreated(LineString path) {}

@EventType
record ZoneEstablished(Polygon boundaries) {}

record GeospatialAssetReadModel(String id, Point location) {}
record GeospatialRouteReadModel(String id, LineString path) {}
record GeospatialZoneReadModel(String id, Polygon boundaries) {}
```
