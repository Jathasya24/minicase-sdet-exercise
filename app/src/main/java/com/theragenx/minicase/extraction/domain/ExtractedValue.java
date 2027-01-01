package com.theragenx.minicase.extraction.domain;

import com.theragenx.minicase.shared.domain.Confidence;

/** One value the reader found, or null, with its confidence. */
public record ExtractedValue<T>(T value, Confidence confidence) {

    static <T> ExtractedValue<T> high(T value) {
        return new ExtractedValue<>(value, Confidence.HIGH);
    }

    static <T> ExtractedValue<T> unknown() {
        return new ExtractedValue<>(null, Confidence.LOW);
    }
}
