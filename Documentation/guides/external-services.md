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
sets need Chronicle 19.273.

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

### Managed identity

For a service that trusts the identity of the Chronicle kernel itself, such as an
Azure service in the same tenant, `withManagedIdentity` registers no credential at
all: the kernel acquires the token with its own identity for the scope you name. It
works only for an identity, scope and host the operator approved in the kernel's
`ExternalServices:ManagedIdentity` configuration, and a later `withBearerToken`,
`withBasicAuth` or `withOAuth` replaces it, as the last authorization wins. Leave the
client id empty for the system-assigned identity; name it for a user-assigned one.
It needs Chronicle 19.283.0 or later.

<!-- validate: body needs=store -->

```kotlin
store.externalServices.register("OrdersApi") { builder ->
    builder
        .http("https://orders.example.com")
        .withManagedIdentity("api://<orders-application-id>/.default")
}

store.externalServices.register("BillingApi") { builder ->
    builder
        .http("https://billing.example.com")
        .withManagedIdentity("api://<billing-application-id>/.default", "<managed-identity-client-id>")
}
```

### Credentials are encrypted at rest

The kernel encrypts the credentials of an external service (basic password, bearer
token, OAuth secret, database password and sensitive header values) with its
encryption certificate before storing them, and never returns them. Nothing changes
in the client. A kernel without a configured certificate refuses to register a
service that carries a credential in production. Prefer stored secrets, below, or a
managed identity, for what an operation sends.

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

## Storing a read model in an external service

An HTTP or gRPC external service can also be the **storage** of a read model,
projected or reduced. Nothing is materialized in Chronicle: the service holds
the state, in the shape the service expects, and Chronicle reads the previous
state back from it. See [External service
sink](/chronicle/sinks/external-service/) for the concept, the echo protection
and the idempotency keys every call carries.

Doing it takes two steps: register the service with its write operations, then
point the read model at them. Writing needs a kernel with external service
sinks; use Chronicle 19.281.0 or later (19.283.0 for everything below), which accepts the registration of a read
model stored in an external service. Stating idempotency per operation, and the
derived replay below, need a kernel that has it (Chronicle 19.283.0 or later).

The kernel refuses a read model stored in a service it does not know, so the
service has to be registered **before** the read model. Automatic registration
registers the read models as soon as the client connects, so turn it off, register
the services, then call `registerAll()`. `register` makes sure the event store
exists, so it works on a store the client has not registered anything in yet:

<!-- validate: skip -->

```kotlin
val client = ChronicleClient(ChronicleOptions.development().withoutAutoRegistration())
val store = client.getEventStore("MyApp")
store.externalServices.register("customers-api") { /* as below */ }
store.registerAll() // the read models stored in the service
```

### Idempotent operations, the idempotency key and replay

Replaying a read model into a service is only safe when sending a write again
leaves the same result. Three things with similar names answer that, and they
are not the same:

| | What it is | Who decides |
| --- | --- | --- |
| **Idempotent operation** | A statement about one write operation: repeating it leaves the same result | You, per operation, when you declare it |
| **Idempotency key** (`Idempotency-Key` header for HTTP, `idempotency-key` metadata for gRPC) | The mechanism: a stable key Chronicle sends with every write, the same one for the same write each time, so a service can recognize a repeat | Chronicle always sends it; the service chooses whether to honor it |
| **Replay policy** (`replay` on the sink) | Whether the observer that writes the read model may be replayed | You, on the read model. It can only *narrow* what the operations allow |

Declaring an operation idempotent is how you say the service honors the key, or
that the write is naturally repeatable, such as a `PUT` that replaces the whole
resource. It changes nothing in what Chronicle sends. A `POST` that creates a new
resource every time and ignores the key is *not* idempotent, however it is
declared.

An HTTP operation that states nothing follows its verb (RFC 9110): `GET`, `PUT`,
`DELETE`, `HEAD` and `OPTIONS` are idempotent, `POST` and `PATCH` are not. A gRPC
method has no verb, so a gRPC write is treated as **not** idempotent unless
stated, and the client makes you state it.

### Declare the write operations

`allowWrites()` lets Chronicle write to the service, and the operations are
named so a sink refers to them. Each has a role: `upsert` creates or replaces an
instance, `remove` removes one, `read` reads one back. The HTTP and gRPC shapes
are separate, and an operation of the wrong shape is refused when the service is
built.

An HTTP operation is a verb and a route relative to the base URL, with `{key}`,
or a placeholder such as `{group}` for a part of a composite key, where the
instance goes. There is one typed declaration per verb, so the verb and the
idempotency it implies are one decision:

| Role | Declarations |
| --- | --- |
| Upsert | `httpPutUpsert` (idempotent), `httpPostUpsert` and `httpPatchUpsert` (not idempotent unless stated) |
| Remove | `httpDeleteRemove` (idempotent), `httpPostRemove` (not idempotent unless stated) |
| Read | `httpGetRead`, `httpPostRead` (a read is always safe to repeat) |

The body is the read model as JSON; `withoutBody()` sends none:

<!-- validate: body needs=store -->

```kotlin
store.externalServices.register("customers-api") { builder ->
    builder
        .http("https://customers.example.com/api")
        .allowWrites()
        .httpPutUpsert("PutCustomer", "/customers/{key}") {
            it.withHeader("X-Source", "chronicle")
        }
        .httpDeleteRemove("DeleteCustomer", "/customers/{key}") {
            it.withoutBody()
        }
        .httpGetRead("GetCustomer", "/customers/{key}")
}
```

Where the verb is not the whole story, state it with `idempotent()` or
`notIdempotent()` in the callback: a `POST` whose service honors the
`Idempotency-Key` header is idempotent, and a `PUT` that appends is not:

<!-- validate: body needs=store -->

```kotlin
store.externalServices.register("orders-api") { builder ->
    builder
        .http("https://orders.example.com")
        .allowWrites()
        .httpPostUpsert("CreateOrder", "/orders/{key}") { it.idempotent() }
        .httpDeleteRemove("CancelOrder", "/orders/{key}") { it.notIdempotent() }
        .httpGetRead("GetOrder", "/orders/{key}")
}
```

`httpUpsert`, `httpRemove` and `httpRead`, which take the verb as text, keep
working and follow the same rule: what is not stated follows the verb.

A resource addressed by several values uses a placeholder for each part of the
composite key, in the path and in the query string. An operation can also shape
its request and say where the instance is in the response:

<!-- validate: body needs=store -->

```kotlin
store.externalServices.register("groups-api") { builder ->
    builder
        .http("https://groups.example.com/api")
        .allowWrites()
        .httpPatchUpsert("PatchMember", "/groups/{group}/users/{user}") {
            it.withPatchBody()
                .idempotent()
                .renameProperty("display_name", "DisplayName")
                .omitProperty("Id")
        }
        .httpGetRead("ListMembers", "/groups/{group}/users") {
            it.selectFromResponse("items").matchResponse("id", "{user}")
        }
}
```

`withMergePatchBody()` sends a JSON Merge Patch and `withValue` adds a fixed
value. A patch is computed from what differs between the state the service holds
and the desired state, over the top level properties, so sending it again changes
nothing, which is why the example above states it `idempotent()`: a `PATCH` is not
idempotent by its verb. A secret does not belong in the registration: see
[Stored secrets](#stored-secrets).

A gRPC operation is a unary method, `package.Service/Method`, and the field of
the request the key goes in. An upsert can also name the field the read model
goes in; without it the read model is the request message. A method has no verb to
say whether repeating it is safe, so a gRPC write states it with an
`ExternalServiceIdempotency`:

<!-- validate: body needs=store -->

```kotlin
import io.cratis.chronicle.externalServices.ExternalServiceIdempotency

store.externalServices.register("customers-grpc") { builder ->
    builder
        .grpc("https://customers.example.com")
        .allowWrites()
        .grpcUpsert(
            "PutCustomer", "customers.Customers/Put", keyField = "id",
            idempotency = ExternalServiceIdempotency.Idempotent,
            bodyField = "customer"
        )
        .grpcRemove(
            "DeleteCustomer", "customers.Customers/Delete", keyField = "id",
            idempotency = ExternalServiceIdempotency.Idempotent
        )
        .grpcRead(
            "GetCustomer", "customers.Customers/Get", keyField = "id"
        )
}
```

The overloads without an `ExternalServiceIdempotency` are deprecated. They still
work, for code written before it existed, and the operation is then treated as not
idempotent, so a sink that uses it cannot be replayed. Java passes every argument,
as there are no default arguments:
`grpcUpsert("PutCustomer", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent, "customer")`.

### Stored secrets

An operation can send a value the kernel keeps in its write-only secret store, so the
value is neither in your registration nor in an event, and never comes back from the
kernel. Set the secret once with `store.secrets`, then name it from the operation with
`withSecretHeader(header, secretName)` or, for a body property, `withSecretValue(serviceName, secretName)`.
Both are for HTTP operations only; a gRPC operation cannot declare a secret. The
`{key}` placeholder (and the placeholders of a composite key) can be part of the
secret name, so every instance uses its own secret. Registering a service whose
operation names a plain secret that is not stored is refused, so set the secrets first.

The `{env:NAME}` operation value that read the kernel's environment, and the client's
`withEnvironmentValue`, are removed: the kernel refuses it. Store the value as a secret
instead.

<!-- validate: body needs=store -->

```kotlin
store.secrets.set("orders-api-key", System.getenv("ORDERS_API_KEY"))
store.secrets.set("customer-42-token", "token-of-customer-42")

store.externalServices.register("orders-api") { builder ->
    builder
        .http("https://orders.example.com")
        .allowWrites()
        .httpPutUpsert("PutOrder", "/orders/{key}") {
            it.withSecretHeader("X-Api-Key", "orders-api-key")
                .withSecretHeader("X-Customer-Token", "customer-{key}-token")
                .withSecretValue("client_secret", "orders-api-key")
        }
}
```

`store.secrets` is `ISecrets`: `set(name, value, scope)`, `remove(name, scope)` (returns
whether it existed) and `list()`, which returns names, scopes and when each was set, never
a value. The scope is `SecretStoreScope.EventStore` by default (every namespace of the
store sees it), `Namespace` (the namespace of this client's event store, which beats an
event store secret of the same name) or `Global` (every event store; only an
administrator can set it). Java uses `SecretsJavaBridge`. A kernel older than 19.283.0 has no secret store.

### Point the read model at the operations

`@ExternalServiceSink` on the read model names the service and its operations.
The read operation is required, because the previous state is read back from the
service; without a remove operation, removals are refused. The same annotation
works for a projection's read model and a reducer's:

<!-- validate: skip -->

```kotlin
@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    remove = "DeleteCustomer",
)
data class Customer(val id: String, val name: String)
```

`replay` is a policy that can only narrow what the operations allow, and it has
three values:

| `replay` | Write operations | Result |
| --- | --- | --- |
| `Derived` (the default, not stated) | All idempotent | Replay is allowed |
| `Derived` | Any not idempotent | The observer is not replayable |
| `Allowed` | All idempotent | Replay is allowed: a replay sends the state again with the same idempotency keys |
| `Allowed` | Any not idempotent | **Refused** when the read model is registered |
| `Disallowed` | Any | The observer that produces the read model is not replayable |

The refusal is the gRPC status `FailedPrecondition` with the reason, which
reaches you as the failure of the registration, naming the operation: mark it
idempotent if the service honors the key, or declare replay `Disallowed`.
`Allowed` is therefore only needed to make the intent explicit, and it is
checked:

<!-- validate: skip -->

```kotlin
@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    replay = ExternalServiceReplay.Allowed,
)
data class CustomerReplayable(val id: String, val name: String)
```

A `@Passive` read model has no observer writing it, so it ignores the annotation.

To write the same state to more than one service in a declared order, name the
further services in `then` with `@ExternalServiceSinkThen`. A removal goes the
other way, the last service first, so a resource that depends on another is
removed before the one it depends on. Every service needs a read operation and a
service can be named only once:

<!-- validate: skip -->

```kotlin
@ExternalServiceSink(
    service = "directory-api",
    upsert = "PutUser",
    read = "GetUser",
    then = [
        ExternalServiceSinkThen(
            service = "groups-api",
            upsert = "PutMembership",
            read = "GetMembership",
            remove = "DeleteMembership",
        ),
    ],
)
data class User(val id: String)
```

## Testing against a live kernel

The client's own specs prove external service sinks for HTTP and gRPC against a
real kernel, with the spec acting as the external service (see
`HttpExternalServiceSinkKernelTests` and `GrpcExternalServiceSinkKernelTests`).
The kernel runs in a container, so it has to reach the server the spec starts on
the host: the specs register the service as `host.docker.internal`. Docker
Desktop resolves that name; on Linux start the kernel with
`--add-host=host.docker.internal:host-gateway`, as the CI workflow does. Set
`CHRONICLE_INTEGRATION_EXTERNAL_SERVICE_HOST` to use another host name or address.

`ExternalServiceIdempotencyKernelTests` proves the derived replay and the
refusal of `Allowed` over a write that is not idempotent, so it needs a kernel
that has per-operation idempotency (Chronicle 19.283.0 or later; CI pins the image
in `.github/workflows/build.yml`). Against an unreleased kernel, publish its
contracts to the local Maven repository and run the build with
`-PuseMavenLocal=true -PchronicleContractsVersion=<version>`, which resolves
`io.cratis:chronicle-contracts` from `mavenLocal()` instead of Maven Central.

## Best practices

- Register external services once at startup, next to your event type and
  observer registrations, so the set of integrations Chronicle knows about
  is easy to find.
- Give services stable, descriptive names — they're the identifier other
  Chronicle features (like webhooks) use to reference the service.
- Keep credentials out of source control; load them from configuration or a
  secret store before passing them to the builder.
