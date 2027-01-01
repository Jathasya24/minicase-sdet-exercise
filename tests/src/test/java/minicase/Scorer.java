package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Locale;

final class Scorer {
  enum Outcome { CORRECT, WRONG, MISSING, EXTRA, ABSENT }

  static boolean empty(JsonNode n) { return n == null || n.isNull() || n.isMissingNode(); }

  static Outcome compare(JsonNode expected, JsonNode actual) {
    if (empty(expected)) return empty(actual) ? Outcome.ABSENT : Outcome.EXTRA;
    if (empty(actual)) return Outcome.MISSING;
    return expected.equals(actual) ? Outcome.CORRECT : Outcome.WRONG;
  }

  /** Case and spacing are ignored; punctuation is kept. */
  static String norm(JsonNode term) {
    return empty(term) ? "" : term.asText().strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
  }
}