```java
import io.cratis.chronicle.captures.ICapture;
import org.jetbrains.annotations.NotNull;

class CapturesIndexInvoiceCapture implements ICapture {
    @NotNull
    @Override
    public String getId() {
        return "5d9c3a54-3e1e-4b8f-a0c8-1f6c2b9d7e10";
    }

    @NotNull
    @Override
    public String getDeclaration() {
        return """
            capture InvoiceCapture
              source api
                api InvoicingApi
                route /invoices
                poll 10m
              key id
              append InvoiceStatusChanged
                when status
                status = $.status
            """;
    }
}
```
