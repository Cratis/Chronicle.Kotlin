```java title="Composite key in a child collection"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.CompositeKeyBuilderFor;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record CompositeOrderCreatedForItems(String customerId, String orderNumber) {}

@EventType
record CompositeItemAddedToOrder(String customerId, String orderNumber, String productId, String variant, int quantity) {}

record CompositeItemKey(String productId, String variant) {}

record CompositeOrderItem(CompositeItemKey id, String productId, String variant, int quantity) {}

record CompositeOrderWithItems(CompositeOrderKey id, List<CompositeOrderItem> orderItems) {}

class CompositeOrderItemsProjection implements IProjectionFor<CompositeOrderWithItems> {
    @Override
    public void define(IProjectionBuilderFor<CompositeOrderWithItems> builder) {
        var orderKeyBuilder = new CompositeKeyBuilderFor();
        orderKeyBuilder.property("customerId", "customerId").property("orderNumber", "orderNumber");
        var itemKeyBuilder = new CompositeKeyBuilderFor();
        itemKeyBuilder.property("productId", "productId").property("variant", "variant");

        var orderKey = orderKeyBuilder.build();
        var itemKey = itemKeyBuilder.build();
        builder
            .from(CompositeOrderCreatedForItems.class, created -> created.usingKey(orderKey))
            .children("orderItems", CompositeOrderItem.class, items -> {
                items.identifiedBy("id")
                    .from(CompositeItemAddedToOrder.class, added -> added.usingParentKey(orderKey).usingKey(itemKey));
            });
    }
}
```
