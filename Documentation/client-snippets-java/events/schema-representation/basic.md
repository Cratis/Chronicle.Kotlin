```java
import io.cratis.fundamentals.concepts.ConceptAs;

// Chronicle uses a string both in JSON and in the event schema.
public record PostalCode(String value) implements ConceptAs<String> {}
```
