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

import static org.junit.jupiter.api.Assertions.assertFalse;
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
        var error = assertRegistrationRefused(PriceRecorded.class);

        assertTrue(error.getMessage().contains("'PriceRecorded'"));
        assertTrue(error.getMessage().contains("annotate the field"));
    }

    @Test
    void registration_rejects_a_default_on_a_java_generic_record_component() {
        var error = assertRegistrationRefused(JavaPropertyDefaultEvents.StorePriceQuoted.class);

        assertTrue(error.getMessage().contains("'StorePriceQuoted'"));
        assertTrue(error.getMessage().contains("'value'"));
        assertTrue(error.getMessage().contains("does not support defaults"));
        assertFalse(error.getMessage().contains("NOK"));
    }

    @Test
    void registration_rejects_a_default_on_a_java_superclass_constructor_parameter() {
        var error = assertRegistrationRefused(JavaPropertyDefaultEvents.SupplierPriceRecorded.class);

        assertTrue(error.getMessage().contains("'SupplierPriceRecorded'"));
        assertTrue(error.getMessage().contains("annotate the field"));
        assertFalse(error.getMessage().contains("19.90"));
    }

    private IllegalArgumentException assertRegistrationRefused(Class<?> event) {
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

        return assertThrows(IllegalArgumentException.class, () ->
            BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE, (scope, continuation) ->
                service.registerSingle(JvmClassMappingKt.getKotlinClass(event), continuation)));
    }
}
