```java
import io.cratis.chronicle.captures.ICapture;
import org.jetbrains.annotations.NotNull;

class CapturesIndexPagedCustomerCapture implements ICapture {
    @NotNull
    @Override
    public String getId() {
        return "customers";
    }

    // The response wraps its list in an envelope and serves it a page at a time: `response` says where the list is,
    // `paging` how to reach the next page and `pages` how many pages to follow at most.
    @NotNull
    @Override
    public String getDeclaration() {
        return """
            capture CustomerCapture
              source api
                api CustomersApi
                route /customers
                poll 5m
                response data.items
                paging token meta.cursor as after
                pages 20
              key id
              append CustomerChanged
                when name
                name = $.name
            """;
    }
}
```
