package com.theragenx.minicase.cases.domain;

import com.theragenx.minicase.catalog.domain.FieldCatalog;
import com.theragenx.minicase.shared.error.FieldError;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The catalog rules for a case and its events. Every check returns the list of field errors. */
public final class CaseRules {

    private final FieldCatalog catalog;

    public CaseRules(FieldCatalog catalog) {
        this.catalog = catalog;
    }

    public List<FieldError> checkCase(LocalDate receiptDate, Integer reporterType, Integer patientAge) {
        List<FieldError> errors = new ArrayList<>();
        if (receiptDate == null) {
            errors.add(new FieldError("receipt_date", "is required"));
        } else if (catalog.receiptDateNotInFuture() && receiptDate.isAfter(LocalDate.now())) {
            errors.add(new FieldError("receipt_date", "must not be in the future"));
        }

        if (reporterType == null) {
            errors.add(new FieldError("reporter_type", "is required"));
        } else if (!catalog.reporterTypes().ids().contains(reporterType)) {
            errors.add(new FieldError("reporter_type", "unknown codelist ID " + reporterType));
        }

        if (patientAge != null) {
            int min = catalog.patientAgeMin();
            int max = catalog.patientAgeMax();
            if (patientAge < min || patientAge >= max) {
                errors.add(new FieldError("patient_age", "must be between " + min + " and " + max));
            }
        }
        return errors;
    }

    public List<FieldError> checkEvent(int index, String term, Boolean serious, LocalDate onsetDate,
                                       LocalDate receiptDate) {
        String prefix = "events[" + index + "]";
        List<FieldError> errors = new ArrayList<>();
        int maxLength = catalog.termMaxLength();
        if (term == null || term.strip().isEmpty()) {
            errors.add(new FieldError(prefix + ".term", "is required"));
        } else if (term.codePointCount(0, term.length()) > maxLength) {
            errors.add(new FieldError(prefix + ".term", "must be at most " + maxLength + " characters"));
        }

        if (serious == null) {
            errors.add(new FieldError(prefix + ".serious", "is required"));
        }

        int years = catalog.onsetYearsBeforeReceipt();
        if (onsetDate != null && receiptDate != null && years != 0) {
            LocalDate earliest = receiptDate.minusYears(years);
            if (onsetDate.isBefore(earliest)) {
                errors.add(new FieldError(prefix + ".onset_date", "must not be before " + earliest));
            }
        }
        return errors;
    }
}
