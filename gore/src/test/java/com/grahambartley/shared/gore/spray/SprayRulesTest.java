package com.grahambartley.shared.gore.spray;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Spray;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SprayRulesTest {

  @ParameterizedTest(name = "bleeds {0}, shot {1}, severing {2}: sprays {3}")
  @CsvSource({
    "true, true, false, true",
    "true, true, true, true",
    "true, false, true, false",
    "true, false, false, false",
    "false, true, false, false"
  })
  @DisplayName("a shot bursts blood from anything that bleeds, and nothing else sprays on a hit")
  void onHit(
      final boolean bleeds, final boolean shot, final boolean severing, final boolean sprays) {
    assertEquals(
        sprays ? Optional.of(Spray.SHOT) : Optional.empty(),
        SprayRules.onHit(bleeds, new Blow(severing, false, shot)));
  }

  @ParameterizedTest(name = "bleeds {0}")
  @CsvSource({"true", "false"})
  @DisplayName("a cut bursts blood only from a body that bleeds")
  void onSever(final boolean bleeds) {
    assertEquals(bleeds ? Spray.SEVER : Spray.NONE, SprayRules.onSever(bleeds));
  }

  @ParameterizedTest(name = "hit at {0}, feet {1}, height {2}: {3}")
  @CsvSource({
    "65.8, 64, 1.8, 1.0",
    "64.9, 64, 1.8, 0.5",
    "64, 64, 1.8, 0.0",
    "70, 64, 1.8, 1.0",
    "63, 64, 1.8, 0.0"
  })
  @DisplayName("the blood comes from the height the shot went in, kept on the body")
  void entryShare(final double hitY, final double feetY, final double height, final float share) {
    assertEquals(share, SprayRules.entryShare(hitY, feetY, height), 1.0E-5F);
  }

  @ParameterizedTest(name = "height {0}")
  @CsvSource({"0", "-1"})
  @DisplayName("a body with no height has no entry point")
  void noHeight(final double height) {
    assertEquals(Float.NaN, SprayRules.entryShare(64.0, 64.0, height));
  }

  @ParameterizedTest(name = "dx {0}, dz {1} -> {2}")
  @CsvSource({"1, 0, 0", "0, 1, 90", "-1, 0, 180", "0, -1, -90", "1, 1, 45"})
  @DisplayName("blood sprays away from whatever struck the blow")
  void sprayYaw(final double dx, final double dz, final float expected) {
    assertEquals(expected, SprayRules.sprayYaw(dx, dz), 1.0e-4F);
  }

  @ParameterizedTest(name = "dx {0}, dz {1}")
  @CsvSource({"0, 0", "0.0, -0.0"})
  @DisplayName("a blow from the same spot has no direction, so the client picks one")
  void noDirection(final double dx, final double dz) {
    assertEquals(Float.NaN, SprayRules.sprayYaw(dx, dz));
  }
}
