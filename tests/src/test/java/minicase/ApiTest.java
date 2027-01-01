package minicase;

import static minicase.Support.*;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.*;
import org.junit.jupiter.api.Test;

class ApiTest {
  @Test void savedAgeMatchesApiAndSqlite() {
    var c = seed("A", "B");
    String id = c.getString("case_id");
    var before = terms(id);
    as(REVIEWER).body(Map.of("patient_age", 60)).patch("/cases/" + id).then().statusCode(200);
    assertEquals(60, read(id).getInt("patient_age"));
    assertEquals(List.of("60"), sql("SELECT patient_age FROM cases WHERE case_id = ?", id));
    assertEquals(before, terms(id));
  }

  @Test void termAccepts255AndRejects256() {
    var c = seed("A");
    String id = c.getString("case_id");
    int a = c.getInt("events[0].record_id");
    String max = "x".repeat(255);
    as(REVIEWER).body(Map.of("events", List.of(event(a, max)))).patch("/cases/" + id)
        .then().statusCode(200);
    as(REVIEWER).body(Map.of("events", List.of(event(a, max + "x")))).patch("/cases/" + id)
        .then().statusCode(422).body("errors[0].field", equalTo("events[0].term"));
    assertEquals(max, terms(id).get(a));
  }

  @Test void rejectedEditChangesNothing() {
    String id = seed("A").getString("case_id");
    Object before = read(id).get("$");
    as(REVIEWER).body(Map.of("patient_age", 121, "receipt_date", "2026-03-01"))
        .patch("/cases/" + id).then().statusCode(422);
    assertEquals(before, read(id).get("$"));
  }

  @Test void rolesArePermittedAndDenied() {
    String id = seed("A").getString("case_id");
    as(READER).get("/cases/" + id).then().statusCode(200);
    as(READER).body(Map.of()).post("/test-api/seed").then().statusCode(403);
    as("wrong-token").get("/cases/" + id).then().statusCode(401);
  }

  // Regression test for D1: fails on the starter, passes after the fix.
  @Test void editingOneEventWhileDeletingAnotherKeepsSiblings() {
    var c = seed("A", "B", "C");
    String id = c.getString("case_id");
    List<Integer> r = c.getList("events.record_id");
    as(REVIEWER).body(Map.of("events", List.of(event(r.get(1), "B edited")),
        "deleted_record_ids", List.of(r.get(2)))).patch("/cases/" + id).then().statusCode(200);
    assertEquals(Map.of(r.get(0), "A", r.get(1), "B edited"), terms(id));
    assertEquals(List.of("A", "B edited"),
        sql("SELECT term FROM events WHERE case_id = ? ORDER BY record_id", id));
  }

  // Nearby correct behaviour: passes before and after.
  @Test void deletingAloneKeepsSiblings() {
    var c = seed("A", "B", "C");
    String id = c.getString("case_id");
    List<Integer> r = c.getList("events.record_id");
    as(REVIEWER).body(Map.of("deleted_record_ids", List.of(r.get(2))))
        .patch("/cases/" + id).then().statusCode(200);
    assertEquals(Map.of(r.get(0), "A", r.get(1), "B"), terms(id));
  }
}