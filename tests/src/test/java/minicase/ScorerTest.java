package minicase;

import static minicase.Scorer.*;
import static minicase.Scorer.Outcome.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class ScorerTest {
  @Test void falseZeroAndMissingAreDifferent() {
    var none = NullNode.getInstance();
    var no = BooleanNode.FALSE;
    var zero = IntNode.valueOf(0);
    assertEquals(MISSING, compare(no, none));
    assertEquals(MISSING, compare(zero, none));
    assertEquals(EXTRA, compare(none, zero));
    assertEquals(WRONG, compare(no, zero));
    assertEquals(ABSENT, compare(none, none));
    assertEquals(CORRECT, compare(zero, zero));
  }
}