package com.theragenx.minicase.cases.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theragenx.minicase.cases.domain.AdverseEvent;
import com.theragenx.minicase.cases.domain.CaseRepository;
import com.theragenx.minicase.cases.domain.CaseSummary;
import com.theragenx.minicase.cases.domain.SafetyCase;
import com.theragenx.minicase.catalog.domain.FieldCatalog;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class SqliteCaseRepository implements CaseRepository {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<LinkedHashMap<String, Object>> MAP = new TypeReference<>() {
    };

    private final SqliteDatabase database;
    private final FieldCatalog catalog;

    SqliteCaseRepository(SqliteDatabase database, FieldCatalog catalog) {
        this.database = database;
        this.catalog = catalog;
    }

    @Override
    public List<CaseSummary> findAll() {
        List<CaseSummary> cases = new ArrayList<>();
        for (Map<String, Object> row : database.query(
                "SELECT c.case_id, c.receipt_date, c.reporter_type, "
                        + "(SELECT COUNT(*) FROM events e WHERE e.case_id = c.case_id) AS event_count "
                        + "FROM cases c ORDER BY c.case_id")) {
            cases.add(new CaseSummary((String) row.get("case_id"), text(row.get("receipt_date")),
                    reporterId(row.get("reporter_type")), ((Number) row.get("event_count")).intValue()));
        }
        return cases;
    }

    @Override
    public Optional<SafetyCase> find(String caseId) {
        List<Map<String, Object>> rows = database.query("SELECT * FROM cases WHERE case_id = ?", caseId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Object> row = rows.get(0);
        List<AdverseEvent> events = new ArrayList<>();
        for (Map<String, Object> event : database.query(
                "SELECT * FROM events WHERE case_id = ? ORDER BY record_id", caseId)) {
            events.add(new AdverseEvent(
                    ((Number) event.get("record_id")).intValue(),
                    text(event.get("term")),
                    flag(event.get("serious")),
                    text(event.get("onset_date")),
                    json(event.get("confidence"))));
        }
        return Optional.of(new SafetyCase(
                (String) row.get("case_id"),
                text(row.get("receipt_date")),
                reporterId(row.get("reporter_type")),
                row.get("patient_age"),
                json(row.get("confidence")),
                events,
                text(row.get("created_at")),
                text(row.get("updated_at"))));
    }

    @Override
    public String nextCaseId() {
        Number count = (Number) database.query("SELECT COUNT(*) AS n FROM cases").get(0).get("n");
        return String.format("MC-%04d", count.longValue() + 1);
    }

    @Override
    public void addCase(String caseId, Object receiptDate, Object reporterType, Object patientAge,
                        Map<String, ?> confidence, String timestamp) {
        database.write("INSERT INTO cases (case_id, receipt_date, reporter_type, patient_age, confidence, "
                        + "created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                caseId, receiptDate, reporterType, patientAge, json(confidence), timestamp, timestamp);
    }

    @Override
    public void addEvent(String caseId, Object term, Object serious, Object onsetDate, Map<String, ?> confidence) {
        database.write("INSERT INTO events (case_id, term, serious, onset_date, confidence) VALUES (?, ?, ?, ?, ?)",
                caseId, term, serious, onsetDate, json(confidence));
    }

    @Override
    public void updateEvent(int recordId, String term, int serious, String onsetDate, Map<String, ?> confidence) {
        database.write("UPDATE events SET term = ?, serious = ?, onset_date = ?, confidence = ? WHERE record_id = ?",
                term, serious, onsetDate, json(confidence), recordId);
    }

    @Override
    public void deleteEvent(int recordId) {
        database.write("DELETE FROM events WHERE record_id = ?", recordId);
    }

    @Override
    public void updateCase(String caseId, String receiptDate, String reporterType, Map<String, ?> confidence,
                           String timestamp) {
        database.write("UPDATE cases SET receipt_date = ?, reporter_type = ?, confidence = ?, updated_at = ? "
                        + "WHERE case_id = ?",
                receiptDate, reporterType, json(confidence), timestamp, caseId);
    }

    @Override
    public void updateCase(String caseId, String receiptDate, String reporterType, Integer patientAge,
                           Map<String, ?> confidence, String timestamp) {
        database.write("UPDATE cases SET receipt_date = ?, reporter_type = ?, patient_age = ?, confidence = ?, "
                        + "updated_at = ? WHERE case_id = ?",
                receiptDate, reporterType, patientAge, json(confidence), timestamp, caseId);
    }

    @Override
    public void deleteAll() {
        database.write("DELETE FROM events");
        database.write("DELETE FROM cases");
        database.write("DELETE FROM sqlite_sequence");
    }

    /** A stored reporter type back to its codelist ID. */
    private Integer reporterId(Object stored) {
        if (stored == null) {
            return null;
        }
        String text = stored.toString();
        if (text.matches("\\d+")) {
            return Integer.valueOf(text);
        }
        return catalog.reporterTypes().idFor(text).orElse(null);
    }

    private static String text(Object stored) {
        return stored == null ? null : stored.toString();
    }

    private static Boolean flag(Object stored) {
        if (stored == null) {
            return null;
        }
        if (stored instanceof Number number) {
            return number.doubleValue() != 0;
        }
        return !stored.toString().isEmpty();
    }

    private static Map<String, Object> json(Object stored) {
        try {
            return JSON.readValue(String.valueOf(stored), MAP);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored confidence is not JSON", e);
        }
    }

    private static String json(Map<String, ?> value) {
        try {
            return JSON.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
