package com.theragenx.minicase.cases.domain;

import java.util.List;
import java.util.Map;

/**
 * A safety case as it is stored: the case fields, their confidence and the adverse events.
 *
 * @param reporterType the reporter type codelist ID
 * @param patientAge   the age in years, as it was stored
 * @param confidence   the confidence of each case field, by field name
 */
public record SafetyCase(
        String caseId,
        String receiptDate,
        Integer reporterType,
        Object patientAge,
        Map<String, Object> confidence,
        List<AdverseEvent> events,
        String createdAt,
        String updatedAt) {
}
