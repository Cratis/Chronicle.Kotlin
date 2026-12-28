// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.json;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JavaTimeSerializationTests {
    private record Appointment(LocalDate date, LocalTime time) {}

    @Test
    void aJavaRecordReadsDatesAndTimesInBothForms() {
        Appointment expected = new Appointment(LocalDate.of(1990, 1, 2), LocalTime.of(10, 15, 30));

        for (String json : new String[] {
            "{\"date\":\"1990-01-02\",\"time\":\"10:15:30\"}",
            "{\"date\":\"1990-01-02T12:00:00\",\"time\":\"0001-01-01T10:15:30\"}"
        }) {
            assertEquals(expected, ChronicleGson.chronicleGson.fromJson(json, Appointment.class));
        }
    }
}
