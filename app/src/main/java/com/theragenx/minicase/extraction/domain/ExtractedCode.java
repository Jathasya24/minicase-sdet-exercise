package com.theragenx.minicase.extraction.domain;

import com.theragenx.minicase.shared.domain.Confidence;

/** A coded value the reader found: the codelist ID, its label and the confidence. */
public record ExtractedCode(Integer value, String label, Confidence confidence) {
}
