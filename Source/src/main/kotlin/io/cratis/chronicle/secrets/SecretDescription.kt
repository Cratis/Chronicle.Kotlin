// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.secrets

import java.time.OffsetDateTime

/**
 * Describes a stored secret. A secret's value is never returned, only what identifies it.
 *
 * @property name The name of the secret.
 * @property scope The scope it is stored in.
 * @property namespace The namespace of a secret with the namespace scope, otherwise empty.
 * @property modified When it was last set, when the kernel reported it.
 */
data class SecretDescription(
    val name: String,
    val scope: SecretStoreScope,
    val namespace: String,
    val modified: OffsetDateTime?
)
