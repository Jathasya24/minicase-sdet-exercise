package com.theragenx.minicase.cases.api;

import com.theragenx.minicase.cases.domain.AdverseEvent;
import com.theragenx.minicase.cases.domain.CaseSummary;
import com.theragenx.minicase.cases.domain.SafetyCase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Case and CaseSummary shapes of openapi.yaml. */
final class CaseJson {

    private CaseJson() {
    }

    static Map<String, Object> of(SafetyCase safetyCase) {
        List<Map<String, Object>> events = new ArrayList<>();
        for (AdverseEvent event : safetyCase.events()) {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("record_id", event.recordId());
            json.put("term", event.term());
            json.put("serious", event.serious());
            json.put("onset_date", event.onsetDate());
            json.put("confidence", event.confidence());
            events.add(json);
        }
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("case_id", safetyCase.caseId());
        json.put("receipt_date", safetyCase.receiptDate());
        json.put("reporter_type", safetyCase.reporterType());
        json.put("patient_age", safetyCase.patientAge());
        json.put("confidence", safetyCase.confidence());
        json.put("events", events);
        json.put("created_at", safetyCase.createdAt());
        json.put("updated_at", safetyCase.updatedAt());
        return json;
    }

    static List<Map<String, Object>> of(List<CaseSummary> summaries) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (CaseSummary summary : summaries) {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("case_id", summary.caseId());
            json.put("receipt_date", summary.receiptDate());
            json.put("reporter_type", summary.reporterType());
            json.put("event_count", summary.eventCount());
            list.add(json);
        }
        return list;
    }
}
