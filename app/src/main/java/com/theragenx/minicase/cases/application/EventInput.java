package com.theragenx.minicase.cases.application;

import java.time.LocalDate;

/** An event as a client sends it. A null {@code recordId} means a new event. */
public record EventInput(Integer recordId, String term, Boolean serious, LocalDate onsetDate) {
}
