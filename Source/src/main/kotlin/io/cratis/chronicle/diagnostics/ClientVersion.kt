// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import java.util.Properties

/** The version of this client, read from a resource the build fills in; `null` when it was not. */
internal object ClientVersion {
    val value: String? by lazy {
        ClientVersion::class.java.getResourceAsStream("client.properties")?.use { stream ->
            Properties().apply { load(stream) }.getProperty("version")
        }?.trim()?.takeUnless { it.isEmpty() || it.startsWith("\${") }
    }
}
