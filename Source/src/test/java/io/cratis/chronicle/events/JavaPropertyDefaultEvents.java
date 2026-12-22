// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events;

public final class JavaPropertyDefaultEvents {
    private JavaPropertyDefaultEvents() {}

    @EventType
    public record PriceChanged(@PropertyDefault("12.5") double price) {}

    @EventType
    public static final class CurrencyChanged {
        @PropertyDefault("\"NOK\"")
        public String currency;
    }
}
