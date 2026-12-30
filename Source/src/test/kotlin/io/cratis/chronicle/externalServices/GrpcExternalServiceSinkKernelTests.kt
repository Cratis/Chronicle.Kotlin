// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import com.google.protobuf.DescriptorProtos.DescriptorProto
import com.google.protobuf.DescriptorProtos.FieldDescriptorProto
import com.google.protobuf.DescriptorProtos.FileDescriptorProto
import com.google.protobuf.DescriptorProtos.FileDescriptorSet
import com.google.protobuf.Descriptors
import com.google.protobuf.DynamicMessage
import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.eventually
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.kernelFacingHost
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.registerServicesThenArtifacts
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.requireKernel
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.staysTrue
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.sinks.ExternalServiceSink
import io.grpc.Context
import io.grpc.Contexts
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.grpc.Server
import io.grpc.ServerCall
import io.grpc.ServerCallHandler
import io.grpc.ServerInterceptor
import io.grpc.ServerInterceptors
import io.grpc.ServerServiceDefinition
import io.grpc.Status
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import io.grpc.stub.ServerCalls
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.InputStream
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

@EventType
data class GrpcSinkAccountOpened(val name: String)

@EventType
data class GrpcSinkAccountRenamed(val name: String)

@EventType
data class GrpcSinkAccountClosed(val reason: String = "")

@ReadModel
@ExternalServiceSink(service = "accounts-grpc", upsert = "PutAccount", read = "GetAccount", remove = "DeleteAccount")
@FromEvent(GrpcSinkAccountOpened::class)
@FromEvent(GrpcSinkAccountRenamed::class)
@RemovedWith(GrpcSinkAccountClosed::class)
data class GrpcSinkAccount(val id: String = "", val name: String = "")

/** A call the test gRPC server received. */
class ReceivedGrpcCall(val method: String, val message: DynamicMessage, val metadata: Map<String, String>)

/**
 * A gRPC server acting as the external service. Its messages are described at run time, and the same description is
 * handed to the kernel as a descriptor set, so neither side needs generated code or server reflection.
 */
class TestGrpcService : AutoCloseable {
    private val metadataKey: Context.Key<Map<String, String>> = Context.key("metadata")

    private val file: Descriptors.FileDescriptor
    private val account: Descriptors.Descriptor
    private val putRequest: Descriptors.Descriptor
    private val keyRequest: Descriptors.Descriptor
    private val ack: Descriptors.Descriptor
    val descriptorSet: ByteArray
    private val state = ConcurrentHashMap<String, DynamicMessage>()
    val calls = CopyOnWriteArrayList<ReceivedGrpcCall>()
    private val server: Server
    val port: Int get() = server.port

    init {
        fun field(name: String, number: Int, type: FieldDescriptorProto.Type, typeName: String? = null) =
            FieldDescriptorProto.newBuilder().setName(name).setNumber(number).setType(type)
                .also { if (typeName != null) it.typeName = typeName }
                .setLabel(FieldDescriptorProto.Label.LABEL_OPTIONAL).build()

        val proto = FileDescriptorProto.newBuilder()
            .setName("accounts.proto").setPackage("accounts").setSyntax("proto3")
            .addMessageType(
                DescriptorProto.newBuilder().setName("Account")
                    .addField(field("id", 1, FieldDescriptorProto.Type.TYPE_STRING))
                    .addField(field("name", 2, FieldDescriptorProto.Type.TYPE_STRING))
            )
            .addMessageType(
                DescriptorProto.newBuilder().setName("PutAccountRequest")
                    .addField(field("id", 1, FieldDescriptorProto.Type.TYPE_STRING))
                    .addField(field("account", 2, FieldDescriptorProto.Type.TYPE_MESSAGE, ".accounts.Account"))
            )
            .addMessageType(
                DescriptorProto.newBuilder().setName("AccountKey")
                    .addField(field("id", 1, FieldDescriptorProto.Type.TYPE_STRING))
            )
            .addMessageType(DescriptorProto.newBuilder().setName("Ack"))
            .addService(
                com.google.protobuf.DescriptorProtos.ServiceDescriptorProto.newBuilder().setName("Accounts")
                    .addMethod(method("Put", ".accounts.PutAccountRequest", ".accounts.Ack"))
                    .addMethod(method("Delete", ".accounts.AccountKey", ".accounts.Ack"))
                    .addMethod(method("Get", ".accounts.AccountKey", ".accounts.Account"))
            )
            .build()
        file = Descriptors.FileDescriptor.buildFrom(proto, emptyArray())
        account = file.findMessageTypeByName("Account")
        putRequest = file.findMessageTypeByName("PutAccountRequest")
        keyRequest = file.findMessageTypeByName("AccountKey")
        ack = file.findMessageTypeByName("Ack")
        descriptorSet = FileDescriptorSet.newBuilder().addFile(proto).build().toByteArray()

        val capture = object : ServerInterceptor {
            override fun <ReqT, RespT> interceptCall(
                call: ServerCall<ReqT, RespT>,
                headers: Metadata,
                next: ServerCallHandler<ReqT, RespT>
            ): ServerCall.Listener<ReqT> {
                val values = headers.keys().filterNot { it.endsWith("-bin") }.associate { key ->
                    key to headers.get(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER)).orEmpty()
                }
                return Contexts.interceptCall(Context.current().withValue(metadataKey, values), call, headers, next)
            }
        }

        val definition = ServerServiceDefinition.builder("accounts.Accounts")
            .addMethod(descriptorFor("Put", putRequest, ack), ServerCalls.asyncUnaryCall<DynamicMessage, DynamicMessage> { request, observer ->
                record("Put", request)
                state[request.getField(putRequest.findFieldByName("id")) as String] =
                    request.getField(putRequest.findFieldByName("account")) as DynamicMessage
                observer.onNext(DynamicMessage.getDefaultInstance(ack))
                observer.onCompleted()
            })
            .addMethod(descriptorFor("Delete", keyRequest, ack), ServerCalls.asyncUnaryCall<DynamicMessage, DynamicMessage> { request, observer ->
                record("Delete", request)
                state.remove(request.getField(keyRequest.findFieldByName("id")) as String)
                observer.onNext(DynamicMessage.getDefaultInstance(ack))
                observer.onCompleted()
            })
            .addMethod(descriptorFor("Get", keyRequest, account), ServerCalls.asyncUnaryCall<DynamicMessage, DynamicMessage> { request, observer ->
                record("Get", request)
                val stored = state[request.getField(keyRequest.findFieldByName("id")) as String]
                if (stored == null) {
                    observer.onError(Status.NOT_FOUND.asRuntimeException())
                } else {
                    observer.onNext(stored)
                    observer.onCompleted()
                }
            })
            .build()
        server = NettyServerBuilder.forAddress(InetSocketAddress(0))
            .addService(ServerInterceptors.intercept(definition, capture))
            .build()
            .start()
    }

    private fun record(method: String, message: DynamicMessage) {
        calls += ReceivedGrpcCall(method, message, metadataKey.get().orEmpty())
    }

    fun callsOf(method: String): List<ReceivedGrpcCall> = calls.filter { it.method == method }

    fun idOf(call: ReceivedGrpcCall): String =
        call.message.getField(call.message.descriptorForType.findFieldByName("id")) as String

    fun nameOf(call: ReceivedGrpcCall): String =
        ((call.message.getField(putRequest.findFieldByName("account")) as DynamicMessage)
            .getField(account.findFieldByName("name"))) as String

    private fun method(name: String, input: String, output: String) =
        com.google.protobuf.DescriptorProtos.MethodDescriptorProto.newBuilder()
            .setName(name).setInputType(input).setOutputType(output).build()

    private fun descriptorFor(name: String, input: Descriptors.Descriptor, output: Descriptors.Descriptor) =
        MethodDescriptor.newBuilder<DynamicMessage, DynamicMessage>()
            .setType(MethodDescriptor.MethodType.UNARY)
            .setFullMethodName(MethodDescriptor.generateFullMethodName("accounts.Accounts", name))
            .setRequestMarshaller(marshaller(input))
            .setResponseMarshaller(marshaller(output))
            .build()

    private fun marshaller(descriptor: Descriptors.Descriptor) = object : MethodDescriptor.Marshaller<DynamicMessage> {
        override fun stream(value: DynamicMessage): InputStream = value.toByteString().newInput()
        override fun parse(stream: InputStream): DynamicMessage = DynamicMessage.parseFrom(descriptor, stream)
    }

    override fun close() {
        server.shutdownNow()
    }
}

/** External service sinks over gRPC on a real kernel, with this test acting as the external service. */
class GrpcExternalServiceSinkKernelTests {
    @Test
    fun `a projection stored in a gRPC external service sends upserts and removals with call metadata`() = runBlocking {
        requireKernel()
        TestGrpcService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(
                    GrpcSinkAccountOpened::class, GrpcSinkAccountRenamed::class, GrpcSinkAccountClosed::class,
                    GrpcSinkAccount::class,
                ).withoutAutoRegistration()
            )
            try {
                val store = registerServicesThenArtifacts(client, "GrpcSink${UUID.randomUUID().toString().replace("-", "").take(12)}") {
                    it.externalServices.register("accounts-grpc") { builder ->
                        builder
                            .grpc("http://$kernelFacingHost:${service.port}")
                            .withGrpcDescriptorSet(service.descriptorSet)
                            .allowWrites()
                            .grpcUpsert("PutAccount", "accounts.Accounts/Put", keyField = "id", idempotency = ExternalServiceIdempotency.Idempotent, bodyField = "account")
                            .grpcRemove("DeleteAccount", "accounts.Accounts/Delete", keyField = "id", idempotency = ExternalServiceIdempotency.Idempotent)
                            .grpcRead("GetAccount", "accounts.Accounts/Get", keyField = "id")
                    }
                }
                val id = "account-1"
                store.eventLog.append(id, GrpcSinkAccountOpened("Ada"))

                eventually { service.callsOf("Put").any { service.idOf(it) == id } }
                val upsert = service.callsOf("Put").first { service.idOf(it) == id }
                assertEquals("Ada", service.nameOf(upsert))
                assertTrue(upsert.metadata["idempotency-key"]?.isNotBlank() == true, upsert.metadata.toString())
                assertTrue(upsert.metadata["x-correlation-id"]?.isNotBlank() == true, upsert.metadata.toString())
                assertTrue(service.callsOf("Get").any { service.idOf(it) == id })

                val puts = service.callsOf("Put").size
                store.eventLog.append(id, GrpcSinkAccountRenamed("Ada"))
                staysTrue { service.callsOf("Put").size == puts }

                store.eventLog.append(id, GrpcSinkAccountRenamed("Grace"))
                eventually { service.callsOf("Put").size == puts + 1 }
                assertEquals("Grace", service.nameOf(service.callsOf("Put").last()))

                store.eventLog.append(id, GrpcSinkAccountClosed())
                eventually { service.callsOf("Delete").any { service.idOf(it) == id } }
                val removal = service.callsOf("Delete").first { service.idOf(it) == id }
                assertTrue(removal.metadata["idempotency-key"]?.isNotBlank() == true, removal.metadata.toString())
            } finally {
                client.dispose()
            }
        }
    }
}
