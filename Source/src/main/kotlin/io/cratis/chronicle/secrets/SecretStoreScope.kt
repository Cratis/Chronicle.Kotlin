// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.secrets

/** Where a stored secret lives, which decides who sees it. */
enum class SecretStoreScope {
    /** Visible to every event store. Only an administrator can set or remove it. */
    Global,

    /** Visible to every namespace of the event store. */
    EventStore,

    /** Visible to one namespace only: the namespace of the client's event store. Takes precedence over the event store scope. */
    Namespace
}
