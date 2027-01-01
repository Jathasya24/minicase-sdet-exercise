package minicase;

import static minicase.Support.*;
import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.TextNode;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ExtractionEvalTest {
  static final ObjectMapper JSON = new ObjectMapper();
  static final Set<String> BASELINE = Set.of(
      "doc-05|onset_date|hepatic enzyme increased|WRONG",
      "doc-08|onset_date|muscle pain|WRONG",
      "doc-09|patient_age||WRONG",
      "doc-03|serious|shortness of breath|MISSING",
      "doc-07|serious|fall with hip fracture|MISSING");

  record Decision(String doc, String field, String term, String expected, String actual,
                  String confidence, Scorer.Outcome outcome) {
    String key() { return doc + "|" + field + "|" + term + "|" + outcome; }
  }

  static void add(List<Decision> out, String doc, String field, String term,
                  JsonNode expected, JsonNode predicted) {
    JsonNode actual = predicted == null ? null : predicted.get("value");
    JsonNode e = expected, a = actual;
    if (field.equals("term")) {
      e = Scorer.empty(e) ? e : TextNode.valueOf(Scorer.norm(e));
      a = Scorer.empty(a) ? a : TextNode.valueOf(Scorer.norm(a));
    }
    out.add(new Decision(doc, field, term, String.valueOf(expected), String.valueOf(actual),
        predicted == null ? null : predicted.path("confidence").asText(), Scorer.compare(e, a)));
  }

  static int agreement(JsonNode expected, JsonNode predicted) {
    int n = 0;
    for (String f : List.of("serious", "onset_date"))
      if (expected.path(f).equals(predicted.path(f).path("value"))) n++;
    return n;
  }

  static List<Decision> score(String doc) throws IOException {
    String text = Files.readString(Path.of("../documents/" + doc + ".txt"));
    String response = as(REVIEWER).body(Map.of("text", text)).post("/extract")
        .then().statusCode(200).extract().asString();
    JsonNode got = JSON.readTree(response).path("fields");
    JsonNode want = JSON.readTree(new File("../expected/" + doc + ".json"));
    var out = new ArrayList<Decision>();
    for (String f : List.of("receipt_date", "reporter_type", "patient_age"))
      add(out, doc, f, "", want.get(f), got.get(f));

    var left = new ArrayList<JsonNode>();
    got.path("events").forEach(left::add);
    for (JsonNode w : want.path("events")) {
      String term = Scorer.norm(w.get("term"));
      JsonNode match = left.stream()
          .filter(p -> Scorer.norm(p.path("term").path("value")).equals(term))
          .max(Comparator.comparingInt(p -> agreement(w, p))).orElse(null);
      left.remove(match);
      for (String f : List.of("term", "serious", "onset_date"))
        add(out, doc, f, term, w.get(f), match == null ? null : match.get(f));
    }
    for (JsonNode p : left)
      for (String f : List.of("term", "serious", "onset_date"))
        add(out, doc, f, Scorer.norm(p.path("term").path("value")), null, p.get(f));
    return out;
  }

  static Map<String, Object> summary(List<Decision> all) {
    var byField = new TreeMap<String, Map<Scorer.Outcome, Integer>>();
    for (Decision d : all)
      for (String key : List.of(d.field(), "pooled"))
        byField.computeIfAbsent(key, k -> new EnumMap<>(Scorer.Outcome.class))
            .merge(d.outcome(), 1, Integer::sum);
    var out = new LinkedHashMap<String, Object>();
    byField.forEach((field, counts) -> {
      int total = counts.entrySet().stream().filter(e -> e.getKey() != Scorer.Outcome.ABSENT)
          .mapToInt(Map.Entry::getValue).sum();
      Object score = total == 0 ? "N/A" : (double) counts.getOrDefault(Scorer.Outcome.CORRECT, 0) / total;
      out.put(field, Map.of("counts", counts, "score", score));
    });
    out.put("high_confidence_wrong_or_extra", all.stream()
        .filter(d -> "High".equals(d.confidence())
            && (d.outcome() == Scorer.Outcome.WRONG || d.outcome() == Scorer.Outcome.EXTRA))
        .toList());
    return out;
  }

  @Test void threeRunsStayWithinBaseline() throws IOException {
    Path dir = Files.createDirectories(Path.of("../test-results/eval"));
    var problems = new ArrayList<String>();
    for (int run = 1; run <= 3; run++) {
      var all = new ArrayList<Decision>();
      for (int i = 1; i <= 10; i++) all.addAll(score(String.format("doc-%02d", i)));
      var pretty = JSON.writerWithDefaultPrettyPrinter();
      pretty.writeValue(dir.resolve("run-" + run + "-detail.json").toFile(), all);
      pretty.writeValue(dir.resolve("run-" + run + "-summary.json").toFile(), summary(all));

      long scored = all.stream().filter(d -> d.outcome() != Scorer.Outcome.ABSENT).count();
      if (scored != 86) problems.add("run " + run + ": scored " + scored + ", expected 86");
      for (Decision d : all)
        if (d.outcome() != Scorer.Outcome.CORRECT && d.outcome() != Scorer.Outcome.ABSENT
            && !BASELINE.contains(d.key()))
          problems.add("run " + run + ": new error " + d.key());
    }
    assertEquals(List.of(), problems);
  }
}