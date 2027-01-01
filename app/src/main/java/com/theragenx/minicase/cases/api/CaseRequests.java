package com.theragenx.minicase.cases.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theragenx.minicase.cases.application.CaseChanges;
import com.theragenx.minicase.cases.application.EventInput;
import com.theragenx.minicase.cases.application.NewCase;
import com.theragenx.minicase.shared.api.BodyReader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns request bodies into commands. Every type error of a body is reported at once. */
final class CaseRequests {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<LinkedHashMap<String, Object>> MAP = new TypeReference<>() {
    };

    private CaseRequests() {
    }

    /** The {"extraction": {...}} body of POST /cases. */
    static Map<String, Object> extraction(JsonNode body) {
        BodyReader reader = new BodyReader();
        JsonNode object = reader.object(body, null);
        JsonNode extraction = null;
        if (object != null) {
            if (!object.has("extraction")) {
                reader.fail("extraction", "Field required");
            } else if (!object.get("extraction").isObject()) {
                reader.fail("extraction", "Input should be a valid dictionary");
            } else {
                extraction = object.get("extraction");
            }
        }
        reader.finish();
        return JSON.convertValue(extraction, MAP);
    }

    static NewCase newCase(JsonNode body) {
        BodyReader reader = new BodyReader();
        JsonNode object = reader.object(body, null);
        NewCase newCase = null;
        if (object != null) {
            LocalDate receipt = reader.date(object, "receipt_date", "receipt_date");
            Integer reporter = reader.integer(object, "reporter_type", "reporter_type");
            Integer age = reader.integer(object, "patient_age", "patient_age");
            List<EventInput> events = object.has("events") ? events(reader, object.get("events")) : List.of();
            newCase = new NewCase(receipt, reporter, age, events);
        }
        reader.finish();
        return newCase;
    }

    static CaseChanges changes(JsonNode body) {
        BodyReader reader = new BodyReader();
        JsonNode object = reader.object(body, null);
        CaseChanges changes = null;
        if (object != null) {
            Set<String> sent = new HashSet<>();
            object.fieldNames().forEachRemaining(sent::add);
            LocalDate receipt = reader.date(object, "receipt_date", "receipt_date");
            Integer reporter = reader.integer(object, "reporter_type", "reporter_type");
            Integer age = reader.integer(object, "patient_age", "patient_age");
            List<EventInput> events = object.has("events") && !object.get("events").isNull()
                    ? events(reader, object.get("events")) : null;
            List<Integer> deleted = object.has("deleted_record_ids")
                    ? recordIds(reader, object.get("deleted_record_ids")) : List.of();
            changes = new CaseChanges(receipt, reporter, age, events, deleted, sent);
        }
        reader.finish();
        return changes;
    }

    private static List<EventInput> events(BodyReader reader, JsonNode value) {
        if (!value.isArray()) {
            reader.fail("events", "Input should be a valid list");
            return List.of();
        }
        List<EventInput> events = new ArrayList<>();
        for (int i = 0; i < value.size(); i++) {
            String path = "events[" + i + "]";
            JsonNode item = value.get(i);
            if (!item.isObject()) {
                reader.fail(path, "Input should be a valid dictionary or object to extract fields from");
                continue;
            }
            events.add(new EventInput(
                    reader.integer(item, "record_id", path + ".record_id"),
                    reader.string(item, "term", path + ".term"),
                    reader.bool(item, "serious", path + ".serious"),
                    reader.date(item, "onset_date", path + ".onset_date")));
        }
        return events;
    }

    private static List<Integer> recordIds(BodyReader reader, JsonNode value) {
        if (!value.isArray()) {
            reader.fail("deleted_record_ids", "Input should be a valid list");
            return List.of();
        }
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < value.size(); i++) {
            String path = "deleted_record_ids[" + i + "]";
            if (value.get(i).isNull()) {
                reader.fail(path, "Input should be a valid integer");
                continue;
            }
            Integer id = reader.toInteger(value.get(i), path);
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }
}
