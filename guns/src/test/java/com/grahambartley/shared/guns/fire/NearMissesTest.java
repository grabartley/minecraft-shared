package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NearMissesTest {

  private static final Box BODY = new Box(-0.3, 0.0, -0.3, 0.3, 1.8, 0.3);

  @ParameterizedTest(name = "passes {0} to the side, ends at {1}: heard {2}")
  @CsvSource({
    "1.0, 10, true",
    "2.29, 10, true",
    "2.31, 10, false",
    "-2.0, 10, true",
    "1.0, -5, false",
    "1.0, -2, true"
  })
  @DisplayName("a shot is heard when it passes within 2 blocks of the body")
  void heard(final double side, final double end, final boolean heard) {
    assertEquals(
        heard,
        NearMisses.heardAt(BODY, new Vec3d(side, 1.0, -10.0), List.of(new Vec3d(side, 1.0, end)))
            .isPresent());
  }

  @Test
  @DisplayName("of many pellets the closest one is the one heard")
  void closest() {
    final Vec3d from = new Vec3d(0.0, 1.0, -10.0);
    final Vec3d at =
        NearMisses.heardAt(
                BODY,
                from,
                List.of(
                    new Vec3d(40.0, 1.0, 10.0),
                    new Vec3d(2.4, 1.0, 10.0),
                    new Vec3d(-40.0, 1.0, 10.0)))
            .orElseThrow();
    assertTrue(at.x > 0.3 && at.x < 2.4);
  }

  @Test
  @DisplayName("a bullet still flying and still closing in waits for its next step")
  void comesCloser() {
    final Vec3d end = new Vec3d(1.0, 1.0, -1.0);
    assertTrue(NearMisses.comesCloser(end, end, true));
    assertFalse(NearMisses.comesCloser(end, end, false));
    assertFalse(NearMisses.comesCloser(new Vec3d(1.0, 1.0, -1.5), end, true));
  }
}
