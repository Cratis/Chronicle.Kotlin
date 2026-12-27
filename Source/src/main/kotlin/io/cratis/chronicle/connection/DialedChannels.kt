// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import io.grpc.ManagedChannel

/**
 * Holds every channel a connection has open, from the moment it is built.
 *
 * A connection can be closed while a dial is still running. Holding the channel before the dial has finished
 * lets [close] reach it, and a channel offered after [close] is shut down instead of being left open.
 */
internal class DialedChannels {
    private val channels = mutableSetOf<ManagedChannel>()
    private var closed = false

    /**
     * Takes responsibility for shutting down [channel].
     *
     * @throws ChronicleConnectionClosed when the connection is already closed; [channel] is then shut down.
     */
    fun hold(channel: ManagedChannel) {
        val held = synchronized(channels) { !closed && channels.add(channel) }
        if (!held) {
            channel.shutdownNow()
            throw ChronicleConnectionClosed()
        }
    }

    /** Shuts down [channel] at once and stops holding it. */
    fun drop(channel: ManagedChannel) {
        synchronized(channels) { channels.remove(channel) }
        channel.shutdownNow()
    }

    /** Refuses every channel from now on, and returns the ones that are open for the caller to shut down. */
    fun close(): List<ManagedChannel> = synchronized(channels) {
        closed = true
        channels.toList().also { channels.clear() }
    }
}
