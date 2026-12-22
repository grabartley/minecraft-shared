package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PelletConeTest {

  @ParameterizedTest(name = "aim ({0}, {1}, {2}), cone {3}, spread {4}, turn {5}")
  @CsvSource({
    "0, 0, 1, 8, 0.0, 0.0",
    "0, 0, 1, 8, 1.0, 0.0",
    "0, 0, 1, 8, 1.0, 0.5",
    "1, 0, 0, 14, 0.7, 0.3",
    "0, 1, 0, 14, 1.0, 0.9",
    "0.3, -0.2, -1, 8, 0.4, 0.75",
    "0, 0, 1, 6, 3.0, 0.1"
  })
  @DisplayName("every pellet leaves inside the cone, and a full spread sits on its rim")
  void insideTheCone(
      final double x,
      final double y,
      final double z,
      final double cone,
      final double spread,
      final double turn) {
    final Vec3d aim = new Vec3d(x, y, z);
    final Vec3d pellet = PelletCone.pellet(aim, cone, spread, turn);
    final double off =
        Math.toDegrees(Math.acos(Math.clamp(pellet.dotProduct(aim.normalize()), -1.0, 1.0)));
    assertEquals(1.0, pellet.length(), 1.0E-9);
    assertTrue(off <= cone + 1.0E-6);
    if (spread >= 1.0) {
      assertEquals(cone, off, 1.0E-6);
    }
  }

  @ParameterizedTest(name = "turn {0}")
  @CsvSource({"0.0", "0.25", "0.5", "0.75"})
  @DisplayName("a zero spread flies straight down the aim whatever the turn")
  void noSpread(final double turn) {
    final Vec3d pellet = PelletCone.pellet(new Vec3d(0, 0, 2), 10, 0.0, turn);
    assertEquals(0.0, pellet.x, 1.0E-9);
    assertEquals(0.0, pellet.y, 1.0E-9);
    assertEquals(1.0, pellet.z, 1.0E-9);
  }

  @ParameterizedTest(name = "cone {0}, spread {1}: {2}")
  @CsvSource({"8, 0, 8", "8, 4, 12", "6, 0, 6", "0, 3, 3", "8, -1, 8"})
  @DisplayName("a volley's cone widens by the shooter's hip, aimed or moving spread")
  void halfAngle(final double cone, final double spread, final double half) {
    assertEquals(half, PelletCone.halfAngle(cone, spread), 1.0E-9);
  }
}
