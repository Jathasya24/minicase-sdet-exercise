package com.theragenx.minicase.cases.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * The changes of one save.
 *
 * @param events           the event rows to add or change, or null when no event is sent
 * @param deletedRecordIds the event rows to delete
 * @param sent             the names of the fields present in the request, even when null
 */
public record CaseChanges(
        LocalDate receiptDate,
        Integer reporterType,
        Integer patientAge,
        List<EventInput> events,
        List<Integer> deletedRecordIds,
        Set<String> sent) {

    public CaseChanges {
        deletedRecordIds = deletedRecordIds == null ? List.of() : List.copyOf(deletedRecordIds);
        sent = Set.copyOf(sent);
    }

    boolean has(String field) {
        return sent.contains(field);
    }
}
