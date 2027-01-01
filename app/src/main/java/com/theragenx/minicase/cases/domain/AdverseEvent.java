package com.theragenx.minicase.cases.domain;

import java.util.Map;

/**
 * One adverse event of a case. Its {@code recordId} stays the same for the life of the row.
 *
 * @param confidence the confidence of each field, by field name
 */
public record AdverseEvent(int recordId, String term, Boolean serious, String onsetDate,
                           Map<String, Object> confidence) {
}
