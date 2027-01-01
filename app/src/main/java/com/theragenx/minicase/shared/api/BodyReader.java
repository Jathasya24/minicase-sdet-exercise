package com.theragenx.minicase.shared.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.theragenx.minicase.shared.error.FieldError;
import com.theragenx.minicase.shared.error.InvalidInputException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads typed values from a JSON body with the same type rules for every call. It collects every
 * problem of one body, then {@link #finish()} fails once with all of them.
 */
public final class BodyReader {

    private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d+");
    private static final Set<String> TRUE_WORDS = Set.of("1", "on", "t", "true", "y", "yes");
    private static final Set<String> FALSE_WORDS = Set.of("0", "off", "f", "false", "n", "no");

    private final List<FieldError> errors = new ArrayList<>();

    public void fail(String field, String message) {
        errors.add(new FieldError(field, message));
    }

    public void finish() {
        if (!errors.isEmpty()) {
            throw new InvalidInputException(errors);
        }
    }

    /** The body as an object, or null (with an error) when it is missing or not an object. */
    public JsonNode object(JsonNode node, String field) {
        if (node == null) {
            fail(field, "Field required");
            return null;
        }
        if (!node.isObject()) {
            fail(field, "Input should be a valid dictionary or object to extract fields from");
            return null;
        }
        return node;
    }

    public String requiredString(JsonNode object, String name) {
        if (!object.has(name)) {
            fail(name, "Field required");
            return null;
        }
        JsonNode value = object.get(name);
        if (!value.isTextual()) {
            fail(name, "Input should be a valid string");
            return null;
        }
        return value.asText();
    }

    public String string(JsonNode object, String name, String field) {
        JsonNode value = object.get(name);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isTextual()) {
            fail(field, "Input should be a valid string");
            return null;
        }
        return value.asText();
    }

    public Integer integer(JsonNode object, String name, String field) {
        JsonNode value = object.get(name);
        return value == null ? null : toInteger(value, field);
    }

    public Integer toInteger(JsonNode value, String field) {
        if (value.isNull()) {
            return null;
        }
        if (value.isBoolean()) {
            return value.booleanValue() ? 1 : 0;
        }
        if (value.isIntegralNumber() && value.canConvertToInt()) {
            return value.intValue();
        }
        if (value.isFloatingPointNumber()) {
            BigDecimal number = value.decimalValue();
            if (number.stripTrailingZeros().scale() <= 0) {
                try {
                    return number.intValueExact();
                } catch (ArithmeticException ignored) {
                    // too large: reported below
                }
            }
        }
        if (value.isTextual() && INTEGER.matcher(value.asText().strip()).matches()) {
            try {
                return Integer.valueOf(value.asText().strip());
            } catch (NumberFormatException ignored) {
                // too large: reported below
            }
        }
        fail(field, "Input should be a valid integer");
        return null;
    }

    public Boolean bool(JsonNode object, String name, String field) {
        JsonNode value = object.get(name);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isBoolean()) {
            return value.booleanValue();
        }
        if (value.isIntegralNumber() && (value.asLong() == 0 || value.asLong() == 1)) {
            return value.asLong() == 1;
        }
        if (value.isTextual()) {
            String word = value.asText().strip().toLowerCase(Locale.ROOT);
            if (TRUE_WORDS.contains(word)) {
                return true;
            }
            if (FALSE_WORDS.contains(word)) {
                return false;
            }
        }
        fail(field, "Input should be a valid boolean");
        return null;
    }

    public LocalDate date(JsonNode object, String name, String field) {
        JsonNode value = object.get(name);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isTextual() && ISO_DATE.matcher(value.asText()).matches()) {
            try {
                return LocalDate.parse(value.asText());
            } catch (DateTimeParseException ignored) {
                // reported below
            }
        }
        fail(field, "Input should be a valid date in the format YYYY-MM-DD");
        return null;
    }
}
