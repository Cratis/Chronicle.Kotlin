```kotlin
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.captures.CaptureDeclarationResult

suspend fun manageInvoiceCapture(store: EventStore, id: String, declaration: String) {
    // Check the declaration without saving anything
    val problems = store.captures.validate(declaration)
    if (problems.isNotEmpty()) return

    // Save it and start it. Repeating this leaves a running capture with the same declaration alone.
    when (val result = store.captures.register(id, declaration)) {
        is CaptureDeclarationResult.Accepted -> println("Registered ${result.capture.name}")
        is CaptureDeclarationResult.Rejected -> result.messages.forEach(::println)
    }

    // Inspect what it appended, most recent first
    val events = store.captures.capturedEvents("InvoiceCapture", 20)
    events.forEach { println("${it.sequenceNumber} ${it.eventTypeId}") }

    // List, stop and delete
    store.captures.getAll().forEach { println("${it.name}: ${it.status}") }
    store.captures.stop(id)
    store.captures.delete(id)
}
```
