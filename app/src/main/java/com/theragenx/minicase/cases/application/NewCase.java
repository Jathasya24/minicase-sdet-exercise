package com.theragenx.minicase.cases.application;

import java.time.LocalDate;
import java.util.List;

/** A complete, valid case to set up for a test. */
public record NewCase(LocalDate receiptDate, Integer reporterType, Integer patientAge, List<EventInput> events) {

    public NewCase {
        events = events == null ? List.of() : List.copyOf(events);
    }
}
