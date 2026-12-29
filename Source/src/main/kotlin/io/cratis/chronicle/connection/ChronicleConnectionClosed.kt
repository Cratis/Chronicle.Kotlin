// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

/** The exception that is thrown when a closed connection is asked to open a channel. */
internal class ChronicleConnectionClosed :
    IllegalStateException("The Chronicle connection is closed. Create a new client to connect again.")
