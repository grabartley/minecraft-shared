package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.PieceFate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceEndTest {

  @ParameterizedTest(name = "over {0}, y {1}, in fluid {2}: gone {3}")
  @CsvSource({
    "false, 64, false, false",
    "true, 64, false, true",
    "false, 64, true, true",
    "false, -127, false, false",
    "false, -129, false, true"
  })
  @DisplayName(
      "a piece goes when its time is up, when it sinks into liquid or falls out of" + " the world")
  void gone(final boolean over, final double y, final boolean fluid, final boolean expected) {
    final PieceLife life =
        over ? PieceLife.at(5000, PieceFate.FADES) : PieceLife.at(0, PieceFate.FADES);
    assertEquals(expected, PieceEnd.gone(life, y, -64, fluid));
  }

  @ParameterizedTest(name = "floor {0}, half depth {1}, scale {2}: {3}")
  @CsvSource({"64, 0.125, 0.9375, 64.1171875", "10.5, 0.25, 1.0, 10.75"})
  @DisplayName("a lying piece rests with its side on the floor, not sunk into it")
  void rest(final double floor, final float halfDepth, final float scale, final double rest) {
    assertEquals(rest, PieceEnd.rest(floor, halfDepth, scale), 1.0e-9);
  }
}
