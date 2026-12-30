---
title: Captures
description: Declare a capture in Kotlin or Java so the Chronicle kernel pulls facts from an external source and appends them to the event log as events.
---

Not everything that matters happens inside your application. An exchange rate
moves, a partner posts a webhook, a supplier's API changes a price. Those are
facts too — and the usual answer is a scheduled job somewhere that polls, maps,
and appends, which nobody owns and nobody notices when it stops.

A capture is that job, declared rather than written, and run by the kernel.

## Declaring one

Implement `ICapture` and discovery saves it with the kernel on connect and
starts it, so the source is live as soon as your application is:

<!-- validate: skip -->

```kotlin
import io.cratis.chronicle.captures.ICapture

class ExchangeRates : ICapture {
    override val id = "exchange-rates"

    override val declaration = """
        capture ExchangeRates
          source api
            api ExchangeRatesApi
            route /rates
            poll 5m
          key currency
          append RateObserved
            when rate
            currency = $.currency
            rate = $.rate
    """.trimIndent()
}
```

The body is a Capture Declaration Language (CDL) document. A capture needs
exactly one `source` block and one `key` directive, and every `append` block
needs a `when` clause. Here `api` names an External Service configured on the
kernel, which holds the base URL and authentication; `route` is appended to
it and `poll` sets the interval. The language belongs to the kernel, which is
what parses and runs it — see the
[Chronicle documentation](https://github.com/Cratis/Chronicle) for its full
shape.

Set `startOnRegistration` to `false` to have the capture saved but held — an
environment where the source is not reachable, or one where starting it is an
operator's decision.

A declaration the kernel cannot parse is reported to standard error naming the
capture, the line and the column. A capture the kernel finds invalid for another
reason, such as an empty declaration, is reported there with the reason. One bad
capture does not take the rest of your application's registration down with it.

## Wrapped and paged responses

An API that wraps its list in an envelope, or serves it a page at a time, is
declared with three more lines in the `source` block: `response` is the dot
separated path to the list, `paging` how to reach the next page, and `pages` the
most pages to follow:

<!-- validate: skip -->

```kotlin
override val declaration = """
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
""".trimIndent()
```

`paging` is one of `url <path>` (the next page's URL at a path), `token <path> as <parameter>`
(a next-page token at a path, sent as a query parameter) or `link` (the `rel="next"`
target of the `Link` header). `pages` is capped by the kernel's `Captures:MaximumPages`;
reaching it with more pages remaining fails the poll instead of reading a truncated
list, and it needs `paging`. These settings are for HTTP external services and need a
kernel of Chronicle 19.283.0 or later.

This client declares a capture as Capture Declaration Language text, as `ICapture.declaration`
or through `store.captures`, so there is no fluent source builder in Kotlin or Java to mirror
the .NET `SelectFromResponse`, `PagedByNextUrl`, `PagedByNextToken`, `PagedByLinkHeader` and
`MaxPages`: the three lines above are what those produce, and the kernel validates them.

## When the declaration is not known at build time

`store.captures` is the whole surface, for declarations that come from
somewhere else — an editor, configuration, an operator:

<!-- validate: skip -->

```kotlin
// Check as it is typed, without saving anything
val problems = store.captures.validate(declaration)

// Save, then start
when (val result = store.captures.save("exchange-rates", declaration)) {
    is CaptureDeclarationResult.Accepted -> store.captures.start(result.capture.id)
    is CaptureDeclarationResult.Rejected -> result.messages.forEach(::println)
}
```

| Member | Does |
| --- | --- |
| `getAll()` | Every capture the store holds, running or not |
| `observeAll()` | The same, re-emitted on every change |
| `register(id, declaration)` | Holds it and runs it; safe to repeat |
| `save(id, declaration)` | Saves under an id, replacing what was there |
| `validate(declaration)` | Checks a declaration without saving anything |
| `start(id)` | Starts it appending |
| `stop(id)` | Stops it. It stays saved |
| `delete(id)` | Removes it entirely |
| `capturedEvents(name, max)` | What the capture appended, newest first |

`register` is what discovery calls for an `ICapture` on every connect, so it is
safe to repeat: a capture the kernel already holds with the same declaration is
left alone, and started if it should run and is not. One whose declaration
changed is stopped first, because the kernel refuses to change a started
capture, then saved and started again.

A declaration is a piece of text, so the first thing that can go wrong is that
the kernel cannot make sense of it. That is an ordinary outcome of writing in a
language rather than an exception, so `save` returns `Accepted` or `Rejected`
and every message names a line and column.

Messages do not by themselves mean rejection — a declaration can be accepted
with something worth telling you. `isSuccess`, or the shape of the result, is
what says whether it took.

A call the kernel refuses outright throws `ChronicleCommandRejected` with the
kernel's reason: an empty declaration, for example, or a `stop` or `delete` of a
capture the store does not hold. Cleanup code that may run more than once can
look in `getAll()` first, or catch the exception.

## What stopping does not undo

Events a capture already appended are facts. Stopping or deleting the capture
changes nothing about them — they stay exactly where they are, and everything
projected from them stays as it was.

From Java, use `CapturesServiceJavaBridge`.
