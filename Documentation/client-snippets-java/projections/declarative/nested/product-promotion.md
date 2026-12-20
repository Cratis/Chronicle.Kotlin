```java title="Product promotion projection"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.time.Instant;

@EventType
record ProductListed(String name, double basePrice) {}

@EventType
record PromotionApplied(String label, int discountPercent, Instant validUntil) {}

@EventType
record PromotionRemoved() {}

record ProductWithNestedPromotion(String name, double basePrice, PromotionForNestedProduct promotion) {}

record PromotionForNestedProduct(String label, int discountPercent, Instant validUntil) {}

class ProductProjectionWithNestedPromotion implements IProjectionFor<ProductWithNestedPromotion> {
    @Override
    public void define(IProjectionBuilderFor<ProductWithNestedPromotion> builder) {
        builder
            .from(ProductListed.class)
            .nested("promotion", PromotionForNestedProduct.class, promotion -> {
                promotion
                    .from(PromotionApplied.class)
                    .clearWith(PromotionRemoved.class);
            });
    }
}
```
