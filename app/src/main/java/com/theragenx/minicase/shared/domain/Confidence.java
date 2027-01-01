package com.theragenx.minicase.shared.domain;

/** How sure the reader is about a value, or that a person checked it. */
public enum Confidence {
    HIGH("High"),
    LOW("Low"),
    REVIEWED("Reviewed");

    private final String label;

    Confidence(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
