---
title: External Services
description: Register named HTTP, gRPC and database external services with the Kotlin and Java client so reactors and captures can call them by name from your application code.
---

This page shows how to register external services using the Chronicle
Kotlin client. An external service is a named endpoint — HTTP, gRPC or
database — that Chronicle-side integrations (such as webhooks or reactor-triggered
calls) can address by name instead of embedding connection details
throughout your code. See [External Services](/chronicle/external-services/)
for the concept this page assumes.

## Registering an HTTP endpoint

`register` takes a name — also used as the service's identifier — and a
callback for configuring the endpoint:

<!-- validate: body needs=store -->

```kotlin
val token = System.getenv("PAYROLL_API_TOKEN")
    ?: error("Set PAYROLL_API_TOKEN to the payroll provider's API token")

store.externalServices.register("payroll-provider") { builder ->
    builder
        .http("https://payroll.example.com/api")
        .withBearerToken(token)
}
```

## Registering a gRPC endpoint

`grpc` describes a gRPC server a [capture](captures.md) can call a method on.
It takes the same authentication and headers as `http`; the headers are sent
as call metadata. A capture on it names the method to call as its route,
`package.Service/Method`, and the kernel reads the method's types through the
server's reflection, so **the server must have gRPC server reflection
enabled**, unless you give the service a descriptor set (below). It needs a
kernel with gRPC external services.

<!-- validate: body needs=store -->

```kotlin
val token = System.getenv("SPECTRUM_TOKEN")
    ?: error("Set SPECTRUM_TOKEN to the gRPC service's API token")

store.externalServices.register("spectrum") { builder ->
    builder
        .grpc("https://spectrum.example.com")
        .withBearerToken(token)
}
```

### A server without reflection

Many servers do not expose reflection. Describe the service with a protobuf
descriptor set instead and the kernel builds the method from it, never asking
the server for its types. Write the set with
`protoc --descriptor_set_out=spectrum.desc --include_imports spectrum.proto`:

<!-- validate: skip -->

```kotlin
store.externalServices.register("spectrum") { builder ->
    builder
        .grpc("https://spectrum.example.com")
        .withGrpcDescriptorSetFile(Path.of("spectrum.desc"))
        .withBearerToken(token)
}
```

What the client registers is what the kernel reads with, so register again when
the service changes (a client does on every connection). `withGrpcDescriptorSet(bytes)`
takes the bytes and `withGrpcReflection()` goes back to the default. Descriptor
sets need Chronicle 19.271.

## Authentication

`IExternalServiceBuilder` supports the same three authentication schemes as
webhooks, plus arbitrary headers:

<!-- validate: skip -->

```kotlin
// Placeholders: supply real values from configuration or a secret store.
builder.withBasicAuth("username", "password")
builder.withBearerToken("token")
builder.withOAuth("https://auth.example.com", "client-id", "client-secret")
builder.withOAuth(
    "https://auth.example.com",
    "client-id",
    "client-secret",
    "api.read api.write",
)
builder.withHeader("X-Custom-Header", "value")
```

The four-argument `withOAuth` adds a scope to the client-credentials token request
the kernel makes. Without a scope, or with an empty one, the request carries no
scope. `IWebhookDefinitionBuilder.withOAuth` takes the same optional scope.

## Registering a database endpoint

Use `msSql` or `postgreSql` instead of `http` to describe a database
endpoint. `port` defaults to the provider's standard port when left at `0`:

<!-- validate: body needs=store -->

```kotlin
val password = System.getenv("PAYROLL_DB_PASSWORD")
    ?: error("Set PAYROLL_DB_PASSWORD to the payroll database password")

store.externalServices.register("payroll-database") { builder ->
    builder.postgreSql(
        host = "payroll-db.internal",
        database = "payroll",
        username = "chronicle",
        password = password
    )
}
```

Add provider-specific connection options with `withOption`:

<!-- validate: skip -->

```kotlin
builder
    .msSql(
        host = "payroll-db.internal",
        database = "payroll",
        username = "chronicle",
        password = "secret"
    )
    .withOption("Encrypt", "true")
```

## Best practices

- Register external services once at startup, next to your event type and
  observer registrations, so the set of integrations Chronicle knows about
  is easy to find.
- Give services stable, descriptive names — they're the identifier other
  Chronicle features (like webhooks) use to reference the service.
- Keep credentials out of source control; load them from configuration or a
  secret store before passing them to the builder.
