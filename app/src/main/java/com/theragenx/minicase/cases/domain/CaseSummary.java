package com.theragenx.minicase.cases.domain;

/** One row of the case list. */
public record CaseSummary(String caseId, String receiptDate, Integer reporterType, int eventCount) {
}
