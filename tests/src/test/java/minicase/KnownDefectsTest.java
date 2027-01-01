package minicase;

import static minicase.Support.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class KnownDefectsTest {
  static void knownDefect(String id, Executable correctBehaviour) {
    assertThrows(AssertionError.class, correctBehaviour,
        id + " now passes: remove its known-defect marker");
  }

  static String newId() { return seed("A").getString("case_id"); }

  static Map<String, Object> v(Object value) { return Map.of("value", value, "confidence", "High"); }

  static Map<String, Object> extraction(int age) {
    return Map.of("extraction", Map.of("fields", Map.of(
        "receipt_date", v("2026-03-14"),
        "reporter_type", Map.of("value", 1, "label", "Physician", "confidence", "High"),
        "patient_age", v(age), "events", List.of())));
  }

  @Test void d2AgeSurvivesSaveWithEvents() {
    String id = newId();
    raw(REVIEWER).body(Map.of("patient_age", 60, "events", List.of(event("new"))))
        .patch("/cases/" + id).then().statusCode(200);
    knownDefect("D2", () -> assertEquals(60, read(id).getInt("patient_age")));
  }

  @Test void d3Age120IsAccepted() {
    String id = newId();
    knownDefect("D3", () -> raw(REVIEWER).body(Map.of("patient_age", 120))
        .patch("/cases/" + id).then().statusCode(200));
  }

  @Test void d4ReaderCannotSave() {
    String id = newId();
    knownDefect("D4", () -> raw(READER).body(Map.of("patient_age", 1))
        .patch("/cases/" + id).then().statusCode(403));
  }

  @Test void d5InvalidExtractionIsRejected() {
    knownDefect("D5", () -> raw(REVIEWER).body(extraction(999))
        .post("/cases").then().statusCode(422));
  }

  @Test void d6ReporterIsStoredAsId() {
    String id = raw(REVIEWER).body(extraction(40)).post("/cases")
        .then().statusCode(201).extract().path("case_id");
    knownDefect("D6", () -> assertEquals(List.of("1"),
        sql("SELECT reporter_type FROM cases WHERE case_id = ?", id)));
  }
}