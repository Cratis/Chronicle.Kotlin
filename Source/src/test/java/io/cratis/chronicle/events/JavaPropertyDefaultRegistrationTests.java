// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events;

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.MethodDescriptor;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlin.jvm.JvmClassMappingKt;
import kotlinx.coroutines.BuildersKt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaPropertyDefaultRegistrationTests {
    @EventType
    public static final class PriceRecorded {
        private final double price;

        PriceRecorded(@PropertyDefault("19.90") double price) {
            this.price = price;
        }
    }

    @Test
    void registration_rejects_a_default_on_a_plain_java_constructor_parameter() {
        var channel = new Channel() {
            @Override
            public String authority() {
                return "unused";
            }

            @Override
            public <Req, Resp> ClientCall<Req, Resp> newCall(MethodDescriptor<Req, Resp> method, CallOptions options) {
                throw new AssertionError("Registration must not call the kernel");
            }
        };
        var service = new EventTypesService("my-store",
            new EventTypesGrpcKt.EventTypesCoroutineStub(channel, CallOptions.DEFAULT));

        var error = assertThrows(IllegalArgumentException.class, () ->
            BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE, (scope, continuation) ->
                service.registerSingle(JvmClassMappingKt.getKotlinClass(PriceRecorded.class), continuation)));

        assertTrue(error.getMessage().contains("'PriceRecorded'"));
        assertTrue(error.getMessage().contains("annotate the field"));
    }
}
