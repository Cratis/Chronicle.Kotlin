// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import Cratis.Chronicle.Contracts.Captures.CapturesGrpcKt
import Cratis.Chronicle.Contracts.Captures.CapturesOuterClass
import Cratis.Chronicle.Contracts.Seeding.EventSeedingGrpcKt
import Cratis.Chronicle.Contracts.Seeding.Seeding as SeedingEnvelopes
import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import Cratis.Chronicle.Contracts.Sequences.Sequences
import Cratis.Chronicle.Contracts.EventSources.EventSourcesGrpcKt
import Cratis.Chronicle.Contracts.EventSources.Eventsources
import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import Cratis.Chronicle.Contracts.ExternalServices.ExternalServicesGrpcKt
import Cratis.Chronicle.Contracts.ExternalServices.Externalservices
import Cratis.Chronicle.Contracts.Identities.IdentitiesGrpcKt
import Cratis.Chronicle.Contracts.Identities.IdentitiesOuterClass
import Cratis.Chronicle.Contracts.Imports.ImportsGrpcKt
import Cratis.Chronicle.Contracts.Imports.ImportsOuterClass
import Cratis.Chronicle.Contracts.Jobs.JobsGrpcKt
import Cratis.Chronicle.Contracts.Jobs.JobsOuterClass
import Cratis.Chronicle.Contracts.Namespaces.NamespacesGrpcKt
import Cratis.Chronicle.Contracts.Namespaces.NamespacesOuterClass
import Cratis.Chronicle.Contracts.ReadModelExplorer.ReadModelExplorerGrpcKt
import Cratis.Chronicle.Contracts.ReadModelExplorer.Readmodelexplorer
import Cratis.Chronicle.Contracts.Observation.Webhooks.ObservationWebhooks
import Cratis.Chronicle.Contracts.Observation.Webhooks.WebhooksGrpcKt
import com.google.protobuf.Descriptors.FieldDescriptor
import com.google.protobuf.Message
import io.cratis.chronicle.captures.CapturesService
import io.cratis.chronicle.captures.ICapture
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.chronicle.eventSequences.EventLog
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.RedactionReason
import io.cratis.chronicle.artifacts.ArtifactRegistrations
import io.cratis.chronicle.artifacts.IRegistrationGate
import io.cratis.chronicle.diagnostics.ChronicleTraces
import io.cratis.chronicle.webhooks.IWebhookDefiner
import io.cratis.chronicle.webhooks.IWebhookDefinitionBuilder
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.eventSources.EventSource
import io.cratis.chronicle.eventSources.EventSources
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.EventTypesService
import io.cratis.chronicle.externalServices.ExternalServicesService
import io.cratis.chronicle.identities.IdentityManagerService
import io.cratis.chronicle.imports.GrpcImportCalls
import io.cratis.chronicle.jobs.JobsService
import io.cratis.chronicle.namespaces.NamespacesService
import io.cratis.chronicle.readModels.DefaultReadModelNamingPolicy
import io.cratis.chronicle.readModels.ReadModelsService
import io.cratis.chronicle.seeding.EventSeedingService
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingService
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.webhooks.Webhook
import io.cratis.chronicle.webhooks.WebhooksService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource

@EventType
private data class EnvelopeSeeded(val value: String)

@EventSource
private class EnvelopeEventSource

private class EnvelopeSeeder : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        builder.forEventSource("source", listOf(EnvelopeSeeded("value")))
    }
}

private class EmptyCapture : ICapture {
    override val id = "00112233-4455-6677-8899-aabbccddeeff"
    override val declaration = ""
}

private class NextCapture : ICapture {
    override val id = "10112233-4455-6677-8899-aabbccddeeff"
    override val declaration = "capture Next"
}

@Webhook(targetUrl = "https://example.com/hook")
private class EnvelopeWebhook : IWebhookDefiner {
    override fun define(builder: IWebhookDefinitionBuilder) = Unit
}

enum class Refusal(val reason: String) {
    UNAUTHORIZED("not allowed"),
    EXCEPTION("kernel blew up"),
    VALIDATION("value is invalid")
}

/** A kernel call, run against whatever envelope the test decides the kernel answers with. */
class KernelCall(
    private val name: String,
    val response: Message,
    val invoke: suspend (Message) -> Any?
) {
    override fun toString() = name
}

/** The envelope contracts repeat per proto file, so the fields are set by name. */
private fun Message.answering(refusal: Refusal?): Message {
    val builder = toBuilder()
    fun find(name: String): FieldDescriptor? = descriptorForType.fields.singleOrNull { it.name.equals(name, ignoreCase = true) }
    fun field(name: String): FieldDescriptor = checkNotNull(find(name))
    builder.setField(field("isAuthorized"), refusal != Refusal.UNAUTHORIZED)
    when (refusal) {
        // Query envelopes carry no reason.
        Refusal.UNAUTHORIZED -> find("authorizationFailureReason")?.let { builder.setField(it, refusal.reason) }
        Refusal.EXCEPTION -> builder.addRepeatedField(field("exceptionMessages"), refusal.reason)
        Refusal.VALIDATION -> {
            val results = field("validationResults")
            val result = builder.newBuilderForField(results)
            val message = result.descriptorForType.fields.single { it.name.equals("message", ignoreCase = true) }
            builder.addRepeatedField(results, result.setField(message, refusal.reason).build())
        }
        null -> Unit
    }
    return builder.build()
}

private inline fun <reified T : Any> call(
    name: String,
    response: Message,
    crossinline arrange: (T, Message) -> Unit,
    crossinline act: suspend (T) -> Any?
) = KernelCall(name, response) { answer ->
    val stub = mockk<T>()
    arrange(stub, answer)
    act(stub)
}

class KernelResultEnvelopeTests {
    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("refusals")
    fun `a refused call throws with the kernel's reason`(call: KernelCall, refusal: Refusal) {
        val error = assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { call.invoke(call.response.answering(refusal)) }
        }

        val carriesReason = refusal != Refusal.UNAUTHORIZED ||
            call.response.descriptorForType.fields.any { it.name.equals("authorizationFailureReason", ignoreCase = true) }
        assertTrue(error.message!!.contains(if (carriesReason) refusal.reason else "not authorized"), error.message)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("calls")
    fun `a successful call without data answers empty`(call: KernelCall) = runBlocking {
        val answer = call.invoke(call.response.answering(null))

        assertTrue(answer == Unit || answer == emptyList<Any>(), "$answer")
    }

    @Test
    fun `a capture is not saved under a new id when the captures cannot be listed`() {
        val stub = mockk<CapturesGrpcKt.CapturesCoroutineStub>()
        coEvery { stub.getCaptures(any(), any()) } returns
            CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance()
                .answering(Refusal.EXCEPTION) as CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse

        assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { CapturesService(STORE, stub).save("00112233-4455-6677-8899-aabbccddeeff", "declaration") }
        }

        coVerify(exactly = 0) { stub.saveCapture(any(), any()) }
    }

    @Test
    fun `a declared capture the kernel finds invalid does not stop registration`() {
        val stub = capturesAnswering(Refusal.VALIDATION)
        val eventStore = eventStoreWith(stub)

        runBlocking { registrationsIn(eventStore).registerAll() }

        coVerify(exactly = 2) { stub.saveCapture(any(), any()) }
        coVerify(exactly = 1) { eventStore.seeding.seed(*anyVararg()) }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Refusal::class, names = ["VALIDATION"], mode = EnumSource.Mode.EXCLUDE)
    fun `a declared capture refused for another reason stops registration`(refusal: Refusal) {
        val eventStore = eventStoreWith(capturesAnswering(refusal))

        assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { registrationsIn(eventStore).registerAll() }
        }

        coVerify(exactly = 0) { eventStore.seeding.seed(*anyVararg()) }
    }

    private fun capturesAnswering(refusal: Refusal) = mockk<CapturesGrpcKt.CapturesCoroutineStub>().also { stub ->
        coEvery { stub.getCaptures(any(), any()) } returns
            CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance()
                .answering(null) as CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse
        coEvery { stub.saveCapture(any(), any()) } returns
            CapturesOuterClass.CommandResult_SaveCaptureResponse.getDefaultInstance()
                .answering(refusal) as CapturesOuterClass.CommandResult_SaveCaptureResponse
    }

    private fun eventStoreWith(stub: CapturesGrpcKt.CapturesCoroutineStub) = mockk<IEventStore>(relaxed = true).also {
        val seeding = mockk<IEventSeedingService>(relaxed = true)
        every { it.seeding } returns seeding
        every { it.captures } returns CapturesService(STORE, stub)
    }

    private fun registrationsIn(eventStore: IEventStore) =
        ArtifactRegistrations(eventStore, KnownClientArtifacts(EmptyCapture::class, NextCapture::class))

    companion object {
        private const val STORE = "store"
        private const val NAMESPACE = "namespace"
        private const val JOB = "00112233-4455-6677-8899-aabbccddeeff"
        private const val CAPTURE = "00112233-4455-6677-8899-aabbccddeeff"

        @JvmStatic
        fun refusals(): List<Arguments> =
            (calls() + importCalls() + registrationCalls() + captureCommandCalls()).flatMap { call -> Refusal.entries.map { Arguments.of(call, it) } }

        @JvmStatic
        fun calls(): List<KernelCall> =
            storeCalls() + observerCalls() + webhookCalls() + captureCalls() + redactionCalls()

        private fun redactionCalls() = listOf<Pair<String, suspend (EventLog) -> Unit>>(
            "redact" to { it.redact(EventSequenceNumber(1), RedactionReason("reason")) },
            "redact for event source" to { it.redactForEventSource("source", RedactionReason("reason")) }
        ).map { (name, act) ->
            call<EventSequencesGrpcKt.EventSequencesCoroutineStub>(
                name,
                Sequences.CommandResult.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.redact(any(), any()) } returns answer as Sequences.CommandResult
                    coEvery { stub.redactForEventSource(any(), any()) } returns answer
                },
                { act(EventLog(STORE, NAMESPACE, it, mockk(relaxed = true), ChronicleTraces.default, IRegistrationGate.open)) }
            )
        }

        private fun storeCalls() = listOf(
            call<NamespacesGrpcKt.NamespacesCoroutineStub>(
                "ensure namespace",
                NamespacesOuterClass.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.ensureNamespace(any(), any()) } returns answer as NamespacesOuterClass.CommandResult },
                { NamespacesService(STORE, it).ensure(NAMESPACE) }
            ),
            call<NamespacesGrpcKt.NamespacesCoroutineStub>(
                "get namespaces",
                NamespacesOuterClass.QueryResult_IEnumerable_NamespaceNamesResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.allNamespaces(any(), any()) } returns
                        answer as NamespacesOuterClass.QueryResult_IEnumerable_NamespaceNamesResponse
                },
                { NamespacesService(STORE, it).getAll() }
            ),
            call<ExternalServicesGrpcKt.ExternalServicesCoroutineStub>(
                "add external service",
                Externalservices.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.addExternalServices(any(), any()) } returns answer as Externalservices.CommandResult },
                { ExternalServicesService(STORE, it).register("service") {} }
            ),
            call<IdentitiesGrpcKt.IdentitiesCoroutineStub>(
                "rename identity",
                IdentitiesOuterClass.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.renameIdentity(any(), any()) } returns answer as IdentitiesOuterClass.CommandResult },
                { IdentityManagerService(STORE, NAMESPACE, it).rename("subject", "name") }
            ),
            call<EventSeedingGrpcKt.EventSeedingCoroutineStub>(
                "seed events",
                SeedingEnvelopes.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.seedEvents(any(), any()) } returns answer as SeedingEnvelopes.CommandResult },
                { EventSeedingService(STORE, NAMESPACE, it).seed(EnvelopeSeeder()) }
            )
        )

        private fun observerCalls() = listOf(
            call<JobsGrpcKt.JobsCoroutineStub>(
                "get jobs",
                JobsOuterClass.QueryResult_IEnumerable_JobSummaryResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.allJobs(any(), any()) } returns answer as JobsOuterClass.QueryResult_IEnumerable_JobSummaryResponse
                },
                { JobsService(STORE, NAMESPACE, it).getJobs() }
            ),
            call<JobsGrpcKt.JobsCoroutineStub>(
                "get job steps",
                JobsOuterClass.QueryResult_IEnumerable_JobStepSummaryResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.getJobSteps(any(), any()) } returns
                        answer as JobsOuterClass.QueryResult_IEnumerable_JobStepSummaryResponse
                },
                { JobsService(STORE, NAMESPACE, it).getJobSteps(JOB) }
            ),
            call<EventTypesGrpcKt.EventTypesCoroutineStub>(
                "get event type generations",
                Eventtypes.QueryResult_IEnumerable_EventTypeDetailsResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.allEventTypeGenerations(any(), any()) } returns
                        answer as Eventtypes.QueryResult_IEnumerable_EventTypeDetailsResponse
                },
                { EventTypesService(STORE, it).getAllGenerationsForEventType("type") }
            ),
            call<ReadModelExplorerGrpcKt.ReadModelExplorerCoroutineStub>(
                "get snapshots",
                Readmodelexplorer.QueryResult_IEnumerable_ReadModelSnapshotResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.allSnapshotsForReadModel(any(), any()) } returns
                        answer as Readmodelexplorer.QueryResult_IEnumerable_ReadModelSnapshotResponse
                },
                { stub ->
                    ReadModelsService(
                        STORE, NAMESPACE, mockk(), mockk(), stub, mockk(), "sink", DefaultReadModelNamingPolicy
                    ).getSnapshotsById(EnvelopeSeeded::class, "key")
                }
            ),
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "observe import",
                ImportsOuterClass.QueryResult_ImportProgressResponse.getDefaultInstance(),
                { stub, answer ->
                    every { stub.observeImport(any(), any()) } returns
                        flowOf(answer as ImportsOuterClass.QueryResult_ImportProgressResponse)
                },
                { GrpcImportCalls(it).observe(ImportsOuterClass.ObserveImportRequest.getDefaultInstance()).toList() }
            )
        )

        /** Import calls answer with a message of their own, so they are not among the calls that answer empty. */
        private fun importCalls() = listOf(
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "begin import",
                ImportsOuterClass.CommandResult_BeginImportResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.beginImport(any(), any()) } returns answer as ImportsOuterClass.CommandResult_BeginImportResponse
                },
                { GrpcImportCalls(it).begin(ImportsOuterClass.BeginImportRequest.getDefaultInstance()) }
            ),
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "add import chunk",
                ImportsOuterClass.CommandResult_AddImportChunkResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.addImportChunk(any(), any()) } returns answer as ImportsOuterClass.CommandResult_AddImportChunkResponse
                },
                { GrpcImportCalls(it).addChunk(ImportsOuterClass.AddImportChunkRequest.getDefaultInstance()) }
            ),
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "complete import",
                ImportsOuterClass.CommandResult_AbandonImportResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.completeImport(any(), any()) } returns answer as ImportsOuterClass.CommandResult_AbandonImportResponse
                },
                { GrpcImportCalls(it).complete(ImportsOuterClass.CompleteImportRequest.getDefaultInstance()) }
            ),
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "abandon import",
                ImportsOuterClass.CommandResult_AbandonImportResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.abandonImport(any(), any()) } returns answer as ImportsOuterClass.CommandResult_AbandonImportResponse
                },
                { GrpcImportCalls(it).abandon(ImportsOuterClass.AbandonImportRequest.getDefaultInstance()) }
            ),
            call<ImportsGrpcKt.ImportsCoroutineStub>(
                "get import",
                ImportsOuterClass.QueryResult_ImportProgressResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.getImport(any(), any()) } returns answer as ImportsOuterClass.QueryResult_ImportProgressResponse
                },
                { GrpcImportCalls(it).get(ImportsOuterClass.GetImportRequest.getDefaultInstance()) }
            )
        )

        private fun registrationCalls() = listOf(
            call<EventTypesGrpcKt.EventTypesCoroutineStub>(
                "register event types",
                Eventtypes.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.registerEventTypes(any(), any()) } returns answer as Eventtypes.CommandResult },
                { EventTypesService(STORE, it).register(EnvelopeSeeded::class) }
            ),
            call<EventTypesGrpcKt.EventTypesCoroutineStub>(
                "register event type",
                Eventtypes.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.registerSingleEventType(any(), any()) } returns answer as Eventtypes.CommandResult },
                { EventTypesService(STORE, it).registerSingle(EnvelopeSeeded::class) }
            ),
            call<EventSourcesGrpcKt.EventSourcesCoroutineStub>(
                "register event sources",
                Eventsources.CommandResult.getDefaultInstance(),
                { stub, answer -> coEvery { stub.registerEventSources(any(), any()) } returns answer as Eventsources.CommandResult },
                { EventSources(STORE, it, KnownClientArtifacts(EnvelopeEventSource::class)).register() }
            )
        )

        private fun captureCommandCalls() = listOf<Triple<String, Message, suspend (CapturesService) -> Any?>>(
            Triple("save capture", CapturesOuterClass.CommandResult_SaveCaptureResponse.getDefaultInstance()) { it.save(CAPTURE, "declaration") },
            Triple("validate capture", CapturesOuterClass.CommandResult_ValidateCaptureDeclarationResponse.getDefaultInstance()) {
                it.validate("declaration")
            },
            Triple("start capture", CapturesOuterClass.CommandResult_StartCaptureResponse.getDefaultInstance()) { it.start(CAPTURE) },
            Triple("stop capture", CapturesOuterClass.CommandResult.getDefaultInstance()) { it.stop(CAPTURE) },
            Triple("delete capture", CapturesOuterClass.CommandResult.getDefaultInstance()) { it.delete(CAPTURE) }
        ).map { (name, response, act) ->
            call<CapturesGrpcKt.CapturesCoroutineStub>(
                name,
                response,
                { stub, answer ->
                    coEvery { stub.getCaptures(any(), any()) } returns
                        CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance()
                            .answering(null) as CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse
                    when (answer) {
                        is CapturesOuterClass.CommandResult_SaveCaptureResponse ->
                            coEvery { stub.saveCapture(any(), any()) } returns answer
                        is CapturesOuterClass.CommandResult_ValidateCaptureDeclarationResponse ->
                            coEvery { stub.validateCaptureDeclaration(any(), any()) } returns answer
                        is CapturesOuterClass.CommandResult_StartCaptureResponse ->
                            coEvery { stub.startCapture(any(), any()) } returns answer
                        is CapturesOuterClass.CommandResult -> {
                            coEvery { stub.stopCapture(any(), any()) } returns answer
                            coEvery { stub.deleteCapture(any(), any()) } returns answer
                        }
                    }
                },
                { act(CapturesService(STORE, it)) }
            )
        }

        private fun webhookCalls() = listOf<Pair<String, suspend (WebhooksService) -> Unit>>(
            "add discovered webhooks" to { it.register(EnvelopeWebhook()) },
            "add webhook" to { it.register("id", "https://example.com/hook") {} },
            "remove webhook" to { it.remove("id") }
        ).map { (name, act) ->
            call<WebhooksGrpcKt.WebhooksCoroutineStub>(
                name,
                ObservationWebhooks.CommandResult.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.addWebhooks(any(), any()) } returns answer as ObservationWebhooks.CommandResult
                    coEvery { stub.removeWebhooks(any(), any()) } returns answer
                },
                { act(WebhooksService(STORE, it)) }
            )
        } + call<WebhooksGrpcKt.WebhooksCoroutineStub>(
            "get webhooks",
            ObservationWebhooks.QueryResult_IEnumerable_WebhookDetailsResponse.getDefaultInstance(),
            { stub, answer ->
                coEvery { stub.getWebhooks(any(), any()) } returns
                    answer as ObservationWebhooks.QueryResult_IEnumerable_WebhookDetailsResponse
            },
            { WebhooksService(STORE, it).getAll() }
        )

        private fun captureCalls() = listOf(
            call<CapturesGrpcKt.CapturesCoroutineStub>(
                "get captures",
                CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance(),
                { stub, answer ->
                    coEvery { stub.getCaptures(any(), any()) } returns
                        answer as CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse
                },
                { CapturesService(STORE, it).getAll() }
            ),
            call<CapturesGrpcKt.CapturesCoroutineStub>(
                "observe captures",
                CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse.getDefaultInstance(),
                { stub, answer ->
                    every { stub.observeCaptures(any(), any()) } returns
                        flowOf(answer as CapturesOuterClass.QueryResult_IEnumerable_CaptureDetailsResponse)
                },
                { CapturesService(STORE, it).observeAll().first() }
            )
        )
    }
}
