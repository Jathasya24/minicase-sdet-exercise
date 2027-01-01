package com.theragenx.minicase.shared.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theragenx.minicase.shared.error.InvalidInputException;
import java.util.Locale;

/** Reads a raw request body. A body that is not JSON fails before anything else is checked. */
public final class JsonBody {

    private static final ObjectMapper JSON = new ObjectMapper();

    private JsonBody() {
    }

    /** The parsed body, or null when the request has no body. */
    public static JsonNode parse(String raw, String contentType) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        if (contentType != null && !isJson(contentType)) {
            return JSON.getNodeFactory().textNode(raw);
        }
        try {
            return JSON.readTree(raw);
        } catch (JsonProcessingException e) {
            throw new InvalidInputException(null, "JSON decode error");
        }
    }

    private static boolean isJson(String contentType) {
        String type = contentType.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
        return type.equals("application/json") || (type.startsWith("application/") && type.endsWith("+json"));
    }
}
