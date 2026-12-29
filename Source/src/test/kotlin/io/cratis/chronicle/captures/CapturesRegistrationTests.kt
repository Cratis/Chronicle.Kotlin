// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.captures

import Cratis.Chronicle.Contracts.Captures.CapturesGrpcKt
import Cratis.Chronicle.Contracts.Captures.CapturesOuterClass
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

/**
 * An application declares the capture it owns and expects the kernel to hold it - once, and without
 * disturbing a capture that is already running exactly as declared.
 */
class CapturesRegistrationTests {

    private val declaration = "capture ExchangeRates\n    from api \"https://example.com/rates\""
    private val captureId = "3fa85f64-5717-4562-b3fc-2c963f66afa6"

    private val stub = mockk<CapturesGrpcKt.CapturesCoroutineStub>()
    private val service = CapturesService("my-store", stub, "Default")

    private fun capture(status: CapturesOuterClass.CaptureStatus, text: String = declaration) =
        CapturesOuterClass.CaptureDetailsResponse.newBuilder()
            .setId(captureId)
            .setName("ExchangeRates")
            .setDeclaration(text)
            .setStatus(status)
            .build()

    private fun holding(vararg held: CapturesOuterClass.CaptureDetailsResponse) {
        val response = CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.newBuilder().setIsAuthorized(true)
        held.forEach { response.addData(it) }
        coEvery { stub.getCaptures(any(), any()) } returns response.build()
    }

    private val authorized = CapturesOuterClass.CommandResult.newBuilder().setIsAuthorized(true).build()

    private val started = CapturesOuterClass.CommandResult_StartCaptureResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(CapturesOuterClass.StartCaptureResponse.newBuilder().build())
        .build()

    private fun saving(status: CapturesOuterClass.CaptureStatus = CapturesOuterClass.CaptureStatus.Stopped) {
        coEvery { stub.saveCapture(any(), any()) } returns
            CapturesOuterClass.CommandResult_SaveCaptureResponse.newBuilder()
                .setIsAuthorized(true)
                .setResponse(CapturesOuterClass.SaveCaptureResponse.newBuilder().setCapture(capture(status)).build())
                .build()
    }

    @Test
    fun `a capture the kernel does not hold is saved and started`() = runBlocking {
        holding()
        saving()
        coEvery { stub.startCapture(any(), any()) } returns started

        val result = service.register(captureId, declaration)

        assertInstanceOf(CaptureDeclarationResult.Accepted::class.java, result)
        coVerify(exactly = 1) { stub.saveCapture(any(), any()) }
        coVerify(exactly = 1) { stub.startCapture(any(), any()) }
    }

    @Test
    fun `a running capture with the same declaration is left alone`() = runBlocking {
        holding(capture(CapturesOuterClass.CaptureStatus.Started))

        val result = service.register(captureId, declaration)

        assertInstanceOf(CaptureDeclarationResult.Accepted::class.java, result)
        coVerify(exactly = 0) { stub.saveCapture(any(), any()) }
        coVerify(exactly = 0) { stub.stopCapture(any(), any()) }
        coVerify(exactly = 0) { stub.startCapture(any(), any()) }
    }

    @Test
    fun `a stopped capture with the same declaration is started`() = runBlocking {
        holding(capture(CapturesOuterClass.CaptureStatus.Stopped))
        coEvery { stub.startCapture(any(), any()) } returns started

        service.register(captureId, declaration)

        coVerify(exactly = 0) { stub.saveCapture(any(), any()) }
        coVerify(exactly = 1) { stub.startCapture(any(), any()) }
    }

    @Test
    fun `a stopped capture with the same declaration stays stopped when it should not run`() = runBlocking {
        holding(capture(CapturesOuterClass.CaptureStatus.Stopped))

        service.register(captureId, declaration, start = false)

        coVerify(exactly = 0) { stub.startCapture(any(), any()) }
    }

    @Test
    fun `a running capture whose declaration changed is stopped before it is saved`() = runBlocking {
        holding(capture(CapturesOuterClass.CaptureStatus.Started, "capture ExchangeRates\n    from api \"https://old.example.com\""))
        coEvery { stub.stopCapture(any(), any()) } returns authorized
        saving()
        coEvery { stub.startCapture(any(), any()) } returns started

        service.register(captureId, declaration)

        coVerifyOrder {
            stub.stopCapture(any(), any())
            stub.saveCapture(any(), any())
            stub.startCapture(any(), any())
        }
    }

    @Test
    fun `a declaration the kernel rejects is reported and not started`() = runBlocking {
        holding()
        coEvery { stub.saveCapture(any(), any()) } returns
            CapturesOuterClass.CommandResult_SaveCaptureResponse.newBuilder()
                .setIsAuthorized(true)
                .setResponse(
                    CapturesOuterClass.SaveCaptureResponse.newBuilder()
                        .addMessages(CapturesOuterClass.CaptureValidationMessage.newBuilder().setMessage("nope").setLine(1).setColumn(2))
                        .build()
                )
                .build()

        val result = service.register(captureId, declaration)

        assertInstanceOf(CaptureDeclarationResult.Rejected::class.java, result)
        coVerify(exactly = 0) { stub.startCapture(any(), any()) }
    }

    @Test
    fun `captured events carry what the capture appended`() = runBlocking {
        val request = slot<CapturesOuterClass.CapturedEventsRequest>()
        coEvery { stub.capturedEvents(capture(request), any()) } returns
            CapturesOuterClass.QueryResult_IEnumerable_CapturedEventResponse.newBuilder()
                .setIsAuthorized(true)
                .addData(
                    CapturesOuterClass.CapturedEventResponse.newBuilder()
                        .setId("42")
                        .setContent("{\"rate\":1.5}")
                        .setContext(
                            CapturesOuterClass.EventContext.newBuilder()
                                .setEventType(CapturesOuterClass.EventType.newBuilder().setId("rate-observed"))
                                .setEventSourceId("usd")
                                .setSequenceNumber(42)
                                .setOccurred(CapturesOuterClass.SerializableDateTimeOffset.newBuilder().setValue("2025-01-01T00:00:00+00:00"))
                        )
                )
                .build()

        val events = service.capturedEvents("ExchangeRates", 10)

        assertEquals("ExchangeRates", request.captured.captureName)
        assertEquals("Default", request.captured.namespace)
        assertEquals(10, request.captured.maxEvents)
        assertEquals(CapturedEvent("42", "{\"rate\":1.5}", "rate-observed", "usd", 42, "2025-01-01T00:00:00+00:00"), events.single())
    }
}
