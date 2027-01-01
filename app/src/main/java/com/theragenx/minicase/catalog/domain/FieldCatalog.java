package com.theragenx.minicase.catalog.domain;

import java.util.Map;
import java.util.Optional;

/**
 * The field rules and codelists of a case, as written in {@code catalog.json}.
 *
 * @param receiptDateNotInFuture  the receipt date may not be after today
 * @param patientAgeMin           the smallest allowed age, in years
 * @param patientAgeMax           the largest allowed age, in years
 * @param termMaxLength           the longest allowed reported term
 * @param onsetYearsBeforeReceipt how many years before the receipt date an onset may be; 0 means no limit
 * @param codelists               the codelists by name
 */
public record FieldCatalog(
        boolean receiptDateNotInFuture,
        int patientAgeMin,
        int patientAgeMax,
        int termMaxLength,
        int onsetYearsBeforeReceipt,
        Map<String, Codelist> codelists) {

    public static final String REPORTER_TYPES = "reporter_types";

    public FieldCatalog {
        codelists = Map.copyOf(codelists);
    }

    public Optional<Codelist> codelist(String name) {
        return Optional.ofNullable(codelists.get(name));
    }

    public Codelist reporterTypes() {
        return codelists.get(REPORTER_TYPES);
    }
}
