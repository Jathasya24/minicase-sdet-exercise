package com.theragenx.minicase.shared.error;

/** One problem with one field. {@code field} is null when the problem is not about a field. */
public record FieldError(String field, String message) {
}
