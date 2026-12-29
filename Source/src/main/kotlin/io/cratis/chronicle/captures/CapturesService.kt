// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.captures

import Cratis.Chronicle.Contracts.Captures.CapturesGrpcKt
import Cratis.Chronicle.Contracts.Captures.CapturesOuterClass
import bcl.Bcl
import io.cratis.chronicle.refuseUnsuccessful
import io.cratis.chronicle.toBclGuid
import io.cratis.chronicle.toTransposedUuid
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implements [ICapturesService] by talking to the kernel over gRPC.
 *
 * @param eventStoreName The event store the captures belong to.
 * @param stub The stub captures are managed through.
 */
class CapturesService(
    private val eventStoreName: String,
    private val stub: CapturesGrpcKt.CapturesCoroutineStub,
    private val namespace: String = ""
) : ICapturesService {

    private val logger = System.getLogger(CapturesService::class.java.name)
    private val reportedLegacyIds = ConcurrentHashMap.newKeySet<UUID>()

    override suspend fun getAll(): List<Capture> = listCaptures().map { it.toClient() }

    override fun observeAll(): Flow<List<Capture>> {
        val request = CapturesOuterClass.ObserveCapturesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .build()
        return stub.observeCaptures(request).map { response ->
            response.ensureSuccess("observe captures").map { it.toClient() }
        }
    }

    override suspend fun capturedEvents(captureName: String, maxEvents: Int): List<CapturedEvent> {
        val request = CapturesOuterClass.CapturedEventsRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setCaptureName(captureName)
            .setNamespace(namespace)
            .setMaxEvents(maxEvents)
            .build()

        val result = stub.capturedEvents(request)
        refuseUnsuccessful(
            "read captured events",
            result.isAuthorized,
            "",
            result.exceptionMessagesList,
            result.validationResultsList.map { it.message }
        )
        return result.dataList.map {
            CapturedEvent(
                id = it.id,
                content = it.content,
                eventTypeId = it.context.eventType.id,
                eventSourceId = it.context.eventSourceId,
                sequenceNumber = it.context.sequenceNumber,
                occurred = it.context.occurred.value
            )
        }
    }

    override suspend fun register(id: String, declaration: String, start: Boolean): CaptureDeclarationResult {
        val held = resolve(id).let { wire -> listCaptures().firstOrNull { it.id.matches(wire) }?.toClient() }

        if (held != null && held.declaration == declaration) {
            if (start && !held.isStarted) {
                val messages = start(id)
                if (messages.isNotEmpty()) return CaptureDeclarationResult.Rejected(messages)
            }
            return CaptureDeclarationResult.Accepted(held)
        }

        if (held != null && held.isStarted) {
            logger.log(System.Logger.Level.WARNING, "Capture $id changed while started; stopping it to save the new declaration.")
            stop(id)
        }

        val saved = save(id, declaration)
        if (saved is CaptureDeclarationResult.Accepted && start) {
            val messages = start(id)
            if (messages.isNotEmpty()) return CaptureDeclarationResult.Rejected(messages)
        }
        return saved
    }

    private fun String.matches(wire: Bcl.Guid): Boolean =
        runCatching { UUID.fromString(this).toBclGuid() == wire }.getOrDefault(false)

    override suspend fun save(id: String, declaration: String): CaptureDeclarationResult {
        val request = CapturesOuterClass.SaveCaptureRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setId(resolve(id))
            .setDeclaration(declaration)
            .build()

        val response = stub.saveCapture(request).ensureSuccess("save capture")
        val messages = response.messagesList.map { it.toClient() }

        // The kernel answers a rejected declaration with messages and no capture, so an absent
        // capture is what says it did not take - not the presence of messages, which a declaration
        // can carry while still being accepted.
        return if (response.hasCapture()) {
            CaptureDeclarationResult.Accepted(response.capture.toClient(), messages)
        } else {
            CaptureDeclarationResult.Rejected(messages)
        }
    }

    override suspend fun validate(declaration: String): List<CaptureValidationMessage> {
        val request = CapturesOuterClass.ValidateCaptureDeclarationRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setDeclaration(declaration)
            .build()

        return stub.validateCaptureDeclaration(request).ensureSuccess("validate capture declaration").messagesList.map { it.toClient() }
    }

    override suspend fun start(id: String): List<CaptureValidationMessage> {
        val request = CapturesOuterClass.StartCaptureRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setCaptureId(resolve(id))
            .build()

        return stub.startCapture(request).ensureSuccess("start capture").messagesList.map { it.toClient() }
    }

    override suspend fun stop(id: String) {
        val request = CapturesOuterClass.StopCaptureRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setCaptureId(resolve(id))
            .build()

        stub.stopCapture(request).ensureSuccess("stop capture")
    }

    override suspend fun delete(id: String) {
        val request = CapturesOuterClass.DeleteCaptureRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setCaptureId(resolve(id))
            .build()

        stub.deleteCapture(request).ensureSuccess("delete capture")
    }

    /**
     * The wire id to address the capture held for [id] by.
     *
     * Earlier clients sent capture ids with the first three groups byte-reversed, so the kernel holds a
     * capture they saved under the transposed form of the id the application supplied. Changing that
     * identity would mean a new capture with no record of what it has already seen, so the capture is
     * kept where it is and addressed there: the correct id when the kernel holds it, otherwise the
     * transposed id when the kernel holds that, otherwise the correct id, which is what a new capture is
     * created under. The kernel has no lookup by id, so this lists the event store's captures.
     */
    private suspend fun resolve(id: String): Bcl.Guid {
        val correct = UUID.fromString(id)
        val legacy = correct.toTransposedUuid()
        if (legacy == correct) return correct.toBclGuid()

        val held = listCaptures().mapNotNull { runCatching { UUID.fromString(it.id) }.getOrNull() }.toSet()
        if (correct in held || legacy !in held) return correct.toBclGuid()

        if (reportedLegacyIds.add(correct)) {
            logger.log(
                System.Logger.Level.INFO,
                "Capture $correct is held under its legacy id $legacy, written by an earlier client version; it is addressed by that id."
            )
        }
        return legacy.toBclGuid()
    }

    private suspend fun listCaptures(): List<CapturesOuterClass.CaptureDetailsResponse> {
        val request = CapturesOuterClass.GetCapturesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .build()
        return stub.getCaptures(request).ensureSuccess("get captures")
    }

    private fun CapturesOuterClass.CaptureDetailsResponse.toClient() = Capture(
        id = id,
        name = name,
        declaration = declaration,
        status = when (status) {
            CapturesOuterClass.CaptureStatus.Started -> CaptureStatus.Started
            else -> CaptureStatus.Stopped
        }
    )

    private fun CapturesOuterClass.CaptureValidationMessage.toClient() =
        CaptureValidationMessage(message, line, column)
}

private fun CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.ensureSuccess(
    operation: String
): List<CapturesOuterClass.CaptureDetailsResponse> {
    refuseUnsuccessful(
        operation,
        isAuthorized,
        "",
        exceptionMessagesList,
        validationResultsList.map { it.message }
    )
    return dataList
}

private fun CapturesOuterClass.CommandResult.ensureSuccess(operation: String) =
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })

private fun CapturesOuterClass.CommandResult_SaveCaptureResponse.ensureSuccess(operation: String): CapturesOuterClass.SaveCaptureResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

private fun CapturesOuterClass.CommandResult_StartCaptureResponse.ensureSuccess(operation: String): CapturesOuterClass.StartCaptureResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

private fun CapturesOuterClass.CommandResult_ValidateCaptureDeclarationResponse.ensureSuccess(operation: String): CapturesOuterClass.ValidateCaptureDeclarationResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}
