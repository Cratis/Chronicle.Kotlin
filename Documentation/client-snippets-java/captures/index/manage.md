```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.captures.CaptureDeclarationResult;
import io.cratis.chronicle.java.CapturesServiceJavaBridge;

class CapturesIndexManage {
    void manageInvoiceCapture(EventStore store, String id, String declaration) {
        var captures = store.getCaptures();

        // Check the declaration without saving anything
        var problems = CapturesServiceJavaBridge.validate(captures, declaration);
        if (!problems.isEmpty()) {
            return;
        }

        // Save it and start it. Repeating this leaves a running capture with the same declaration alone.
        var result = CapturesServiceJavaBridge.register(captures, id, declaration, true);
        if (result instanceof CaptureDeclarationResult.Rejected rejected) {
            rejected.getMessages().forEach(System.out::println);
        }

        // Inspect what it appended, most recent first
        CapturesServiceJavaBridge.capturedEvents(captures, "InvoiceCapture", 20)
            .forEach(event -> System.out.println(event.getSequenceNumber() + " " + event.getEventTypeId()));

        // List, stop and delete
        CapturesServiceJavaBridge.getAll(captures)
            .forEach(capture -> System.out.println(capture.getName() + ": " + capture.getStatus()));
        CapturesServiceJavaBridge.stop(captures, id);
        CapturesServiceJavaBridge.delete(captures, id);
    }
}
```
