package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NewCutsTest {

  @ParameterizedTest(name = "seen before {0}, cut at {1}, now {2}: {3}")
  @CsvSource({
    "true, 100, 101, true",
    "true, 100, 5000, true",
    "false, 100, 105, true",
    "false, 100, 110, true",
    "false, 100, 111, false",
    "false, 100, 9000, false"
  })
  @DisplayName("a part counts as newly cut once: when it goes, or when a body arrives just cut")
  void fresh(final boolean seen, final long cutAt, final long now, final boolean isNew) {
    final BodyState after = BodyState.WHOLE.cut(BodyPart.RIGHT_LEG, cutAt, 0);
    assertEquals(
        isNew ? List.of(BodyPart.RIGHT_LEG) : List.of(),
        NewCuts.of(seen ? BodyState.WHOLE : null, after, now));
  }

  @ParameterizedTest(name = "{0} already gone")
  @CsvSource({"HEAD", "LEFT_ARM"})
  @DisplayName("a part already gone last time is not new, but a second cut is")
  void secondCut(final BodyPart gone) {
    final BodyState before = BodyState.WHOLE.cut(gone, 0L, 0);
    final BodyState after = before.cut(BodyPart.RIGHT_ARM, 500L, 0);
    assertEquals(List.of(BodyPart.RIGHT_ARM), NewCuts.of(before, after, 500L));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({"RIGHT_ARM", "LEFT_LEG"})
  @DisplayName("a replaced limb cut off is not a new cut, since nothing of the body flies")
  void replacedCut(final BodyPart part) {
    final BodyState before = BodyState.WHOLE.fit(part, 0L);
    assertEquals(List.of(), NewCuts.of(before, before.cut(part, 500L, 0), 500L));
  }
}
