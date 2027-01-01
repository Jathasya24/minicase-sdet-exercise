package com.theragenx.minicase.cases.application;

import java.util.List;
import java.util.Map;

/** Reads the free-form extraction that a client sends to create a case. */
final class ExtractedFields {

    private ExtractedFields() {
    }

    static boolean isEmpty(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof Map<?, ?> map) {
            return map.isEmpty();
        }
        if (value instanceof List<?> list) {
            return list.isEmpty();
        }
        if (value instanceof String text) {
            return text.isEmpty();
        }
        if (value instanceof Boolean flag) {
            return !flag;
        }
        if (value instanceof Number number) {
            return number.doubleValue() == 0;
        }
        return false;
    }

    static Map<?, ?> field(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw new IllegalArgumentException("An extracted field must be an object, got " + value);
    }

    /** The value of one extracted field, without its confidence. */
    static Object plain(Object value) {
        if (isEmpty(value)) {
            return null;
        }
        Map<?, ?> field = field(value);
        return field.containsKey("label") ? field.get("label") : field.get("value");
    }

    static Object confidence(Object value) {
        return isEmpty(value) ? null : field(value).get("confidence");
    }

    /** A value as SQLite stores it. */
    static Object stored(Object value) {
        if (value instanceof Boolean flag) {
            return flag ? 1 : 0;
        }
        if (value == null || value instanceof String || value instanceof Number) {
            return value;
        }
        throw new IllegalArgumentException("Cannot store " + value);
    }

    /** A seriousness flag as SQLite stores it: 1, 0 or null. */
    static Object storedFlag(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean flag) {
            return flag ? 1 : 0;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Integer.parseInt(value.toString().strip());
    }
}
