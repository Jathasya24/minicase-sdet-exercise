package minicase;

import static io.restassured.RestAssured.given;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import org.sqlite.SQLiteConfig;

final class Support {
  static final String BASE = System.getProperty("baseUrl", "http://127.0.0.1:8000");
  static final String DB = System.getProperty("dbPath", "../data/minicase.db");
  static final String REVIEWER = "reviewer-token-7f3a", READER = "reader-token-2c9d";

  // Validate responses only: rejection tests send invalid requests on purpose.
  static final OpenApiValidationFilter CONTRACT = new OpenApiValidationFilter(
      OpenApiInteractionValidator
          .createForSpecificationUrl(Path.of("../openapi.yaml").toAbsolutePath().toString())
          .withLevelResolver(LevelResolver.create()
              .withLevel("validation.request", ValidationReport.Level.IGNORE).build())
          .build());

  static RequestSpecification raw(String token) {
    return given().baseUri(BASE).header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
  }

  static RequestSpecification as(String token) { return raw(token).filter(CONTRACT); }

  static Map<String, Object> event(String term) {
    return Map.of("term", term, "serious", false, "onset_date", "2026-03-10");
  }

  static Map<String, Object> event(int recordId, String term) {
    var e = new HashMap<>(event(term));
    e.put("record_id", recordId);
    return e;
  }

  static JsonPath seed(String... terms) {
    var body = Map.of("receipt_date", "2026-03-14", "reporter_type", 1, "patient_age", 54,
        "events", Arrays.stream(terms).map(Support::event).toList());
    return as(REVIEWER).body(body).post("/test-api/seed").then().statusCode(201).extract().jsonPath();
  }

  static JsonPath read(String id) {
    return as(REVIEWER).get("/cases/" + id).then().statusCode(200)
        .contentType(ContentType.JSON).extract().jsonPath();
  }

  static Map<Integer, String> terms(String id) {
    var out = new HashMap<Integer, String>();
    List<Map<String, Object>> events = read(id).getList("events");
    events.forEach(e -> out.put((Integer) e.get("record_id"), (String) e.get("term")));
    return out;
  }

  /** Read-only query; returns the first column of every row as text. */
  static List<String> sql(String query, Object arg) {
    var config = new SQLiteConfig();
    config.setReadOnly(true);
    try (Connection c = config.createConnection("jdbc:sqlite:" + DB);
         PreparedStatement s = c.prepareStatement(query)) {
      s.setObject(1, arg);
      var out = new ArrayList<String>();
      try (ResultSet r = s.executeQuery()) {
        while (r.next()) out.add(r.getString(1));
      }
      return out;
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
  }
}