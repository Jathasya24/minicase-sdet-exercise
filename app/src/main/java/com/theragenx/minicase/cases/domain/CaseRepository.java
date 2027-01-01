package com.theragenx.minicase.cases.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stores cases and their events. Values are stored as given: a coded value as its codelist ID,
 * a date as YYYY-MM-DD and a flag as 1 or 0.
 */
public interface CaseRepository {

    List<CaseSummary> findAll();

    Optional<SafetyCase> find(String caseId);

    /** The ID for the next new case: MC-0001, MC-0002, ... */
    String nextCaseId();

    void addCase(String caseId, Object receiptDate, Object reporterType, Object patientAge,
                 Map<String, ?> confidence, String timestamp);

    void addEvent(String caseId, Object term, Object serious, Object onsetDate, Map<String, ?> confidence);

    void updateEvent(int recordId, String term, int serious, String onsetDate, Map<String, ?> confidence);

    void deleteEvent(int recordId);

    void updateCase(String caseId, String receiptDate, String reporterType, Map<String, ?> confidence,
                    String timestamp);

    void updateCase(String caseId, String receiptDate, String reporterType, Integer patientAge,
                    Map<String, ?> confidence, String timestamp);

    /** Removes every case and event, and starts the IDs again. */
    void deleteAll();
}
