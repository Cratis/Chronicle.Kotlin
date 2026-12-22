```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;
import java.math.BigDecimal;
import java.util.List;

public class ModelBoundCartRemoval {
    @EventType
    public record ShoppingCartCreated(String customerName) {}

    @EventType
    public record ItemAddedToCart(String itemId, String productName, BigDecimal price) {}

    @EventType
    public record ItemRemovedFromCart(String cartId, String itemId) {}

    @EventType
    public record CartCheckedOut() {}

    @EventType
    public record CartAbandoned() {}

    @ReadModel
    @FromEvent(eventType = ShoppingCartCreated.class)
    @RemovedWith(eventType = CartCheckedOut.class)
    @RemovedWith(eventType = CartAbandoned.class)
    public static class ShoppingCart {
        @SetFrom(propertyPath = "customerName", eventType = ShoppingCartCreated.class)
        public String customer = "";

        // Put single-item removal on the collection rather than on the child type.
        @ChildrenFrom(eventType = ItemAddedToCart.class, key = "itemId", identifiedBy = "itemId")
        @RemovedWith(eventType = ItemRemovedFromCart.class, key = "itemId", parentKey = "cartId")
        public List<CartItem> items = List.of();
    }

    public static class CartItem {
        public String itemId = "";

        @SetFrom(propertyPath = "productName", eventType = ItemAddedToCart.class)
        public String product = "";

        public BigDecimal price = BigDecimal.ZERO;
    }
}
```
