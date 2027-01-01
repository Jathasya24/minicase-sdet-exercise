package com.theragenx.minicase.extraction.api;

import com.theragenx.minicase.extraction.domain.ExtractedCode;
import com.theragenx.minicase.extraction.domain.ExtractedEvent;
import com.theragenx.minicase.extraction.domain.ExtractedValue;
import com.theragenx.minicase.extraction.domain.Extraction;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Extraction shape of openapi.yaml. */
final class ExtractionJson {

    private ExtractionJson() {
    }

    static Map<String, Object> of(Extraction extraction) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("receipt_date", value(extraction.receiptDate()));
        fields.put("reporter_type", code(extraction.reporterType()));
        fields.put("patient_age", value(extraction.patientAge()));
        List<Map<String, Object>> events = new ArrayList<>();
        for (ExtractedEvent event : extraction.events()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("term", value(event.term()));
            item.put("serious", value(event.serious()));
            item.put("onset_date", value(event.onsetDate()));
            events.add(item);
        }
        fields.put("events", events);
        return Map.of("fields", fields);
    }

    private static Map<String, Object> value(ExtractedValue<?> value) {
        Map<String, Object> json = new LinkedHashMap<>();
        Object found = value.value();
        json.put("value", found instanceof LocalDate date ? date.toString() : found);
        json.put("confidence", value.confidence().label());
        return json;
    }

    private static Map<String, Object> code(ExtractedCode code) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("value", code.value());
        json.put("label", code.label());
        json.put("confidence", code.confidence().label());
        return json;
    }
}
