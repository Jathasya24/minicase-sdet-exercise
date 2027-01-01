package com.theragenx.minicase.extraction.domain;

import java.time.LocalDate;
import java.util.List;

/** What the reader found in one report. */
public record Extraction(
        ExtractedValue<LocalDate> receiptDate,
        ExtractedCode reporterType,
        ExtractedValue<Integer> patientAge,
        List<ExtractedEvent> events) {
}
