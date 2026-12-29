// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.captures

import kotlinx.coroutines.flow.Flow

/**
 * The captures an event store holds: sources outside Chronicle, pulled in and appended as events.
 *
 * A capture is defined by a Capture Declaration Language document. The kernel parses it, holds it,
 * and runs it - so the client's job is to get declarations to the kernel and to report back what it
 * made of them.
 *
 * Most applications never touch this directly: declare an [ICapture] and discovery saves and starts
 * it on connect. Reach for this when the declaration is not known at build time - one being written
 * in an editor and validated as it is typed, or read from configuration - or to inspect and control
 * what is running.
 *
 * Client versions before the .NET GUID fix sent capture ids with the first three groups byte-reversed,
 * so the kernel holds a capture they saved under that transposed id. [save], [start], [stop] and
 * [delete] keep addressing such a capture by the id the kernel holds rather than moving it: they use
 * the given id when the kernel holds a capture under it, otherwise its transposed form when the kernel
 * holds that, and otherwise the given id, so a new capture is created under it. The capture keeps its
 * record of what it has already seen, so nothing is appended twice. [getAll] and [observeAll] list it
 * under the transposed id. To decide, each of these calls first lists the event store's captures.
 */
interface ICapturesService {
    /**
     * Every capture the event store holds, running or not.
     *
     * @return The captures, in whatever order the kernel returns them.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the query.
     */
    suspend fun getAll(): List<Capture>

    /**
     * Every capture, re-emitted whenever any of them changes.
     *
     * Use this rather than polling [getAll] to keep a view of what is running up to date.
     *
     * @return A flow emitting the full set on every change.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel refuses or fails the query; the flow fails with it.
     */
    fun observeAll(): Flow<List<Capture>>

    /**
     * The events the capture named [captureName] has appended, most recent first.
     *
     * @param captureName The name of the capture, as its declaration names it.
     * @param maxEvents How many events to return at most; zero leaves it to the kernel, which returns 200.
     * @return The captured events, most recent first.
     */
    suspend fun capturedEvents(captureName: String, maxEvents: Int = 0): List<CapturedEvent>

    /**
     * Makes the kernel hold [declaration] under [id], and run it when [start] is set.
     *
     * This is what discovery does for an [ICapture] on every connect, and it is safe to repeat: a
     * capture the kernel already holds with the same declaration is left alone (and started if it should
     * be running and is not). One whose declaration changed is stopped first, because the kernel refuses
     * to change a started capture, then saved and, when [start] is set, started again.
     *
     * @param id The identifier to hold the capture under.
     * @param declaration The Capture Declaration Language document.
     * @param start Whether the capture should be running afterwards.
     * @return Whether the kernel accepted it, and what it had to say.
     */
    suspend fun register(id: String, declaration: String, start: Boolean = true): CaptureDeclarationResult

    /**
     * Saves [declaration] under [id], replacing whatever was held there.
     *
     * Saving does not start the capture. A rejected declaration changes nothing.
     *
     * See [ICapturesService] for how a capture an earlier client version saved is addressed.
     *
     * @param id The identifier to hold the capture under.
     * @param declaration The Capture Declaration Language document.
     * @return The capture as saved, or what is wrong with the declaration.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel rejects the call, for example because [declaration] is empty.
     */
    suspend fun save(id: String, declaration: String): CaptureDeclarationResult

    /**
     * Checks [declaration] without saving anything.
     *
     * This is what an editor calls as the declaration is typed.
     *
     * @param declaration The document to check.
     * @return Empty when the kernel is happy with it; otherwise what is wrong, with line and column.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel rejects the call, for example because [declaration] is empty.
     */
    suspend fun validate(declaration: String): List<CaptureValidationMessage>

    /**
     * Starts the capture held under [id], so it begins appending what its source produces.
     *
     * @param id The capture to start.
     * @return Empty when it started; otherwise why it could not.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel rejects the call, for example because it holds no such capture.
     */
    suspend fun start(id: String): List<CaptureValidationMessage>

    /**
     * Stops the capture held under [id]. It stays saved, and can be started again.
     *
     * @param id The capture to stop.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel rejects the call, for example because it holds no such capture.
     */
    suspend fun stop(id: String)

    /**
     * Removes the capture held under [id] entirely.
     *
     * Events it already appended are facts and stay exactly where they are.
     *
     * @param id The capture to delete.
     * @throws io.cratis.chronicle.eventSequences.ChronicleCommandRejected if the kernel rejects the call, for example because it holds no such capture.
     */
    suspend fun delete(id: String)
}
