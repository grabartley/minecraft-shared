package com.grahambartley.shared.gore.bleed;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.LimbCondition;
import com.grahambartley.shared.gore.body.LostPart;
import com.grahambartley.shared.gore.body.Regrow;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WoundStageTest {

  @ParameterizedTest(name = "cut at 100 bleeding {0} ticks, regrow left {1}, at {2}: {3}")
  @CsvSource({
    "1200, -1, 150, FRESH",
    "1200, -1, 1299, FRESH",
    "1200, -1, 1300, CLOSED",
    "0, -1, 100, CLOSED",
    "400, 9500, 150, FRESH",
    "400, 9500, 9000, CLOSED"
  })
  @DisplayName("an open wound is fresh, and it closes over once it stops bleeding")
  void stage(final int bleedTicks, final int left, final long now, final WoundStage expected) {
    final LostPart lost =
        new LostPart(
            LimbCondition.MISSING,
            100L,
            bleedTicks,
            left < 0 ? Optional.empty() : Optional.of(new Regrow(left, 24_000)));
    assertEquals(expected, WoundStage.of(lost, now));
  }
}
