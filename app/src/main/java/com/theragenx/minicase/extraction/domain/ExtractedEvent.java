package com.theragenx.minicase.extraction.domain;

import java.time.LocalDate;

/** One adverse event the reader found. */
public record ExtractedEvent(
        ExtractedValue<String> term,
        ExtractedValue<Boolean> serious,
        ExtractedValue<LocalDate> onsetDate) {
}
