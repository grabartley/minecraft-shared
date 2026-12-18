package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceThrowTest {

  @ParameterizedTest(name = "look {0}, invisible {1}, hidden {2}: {3}")
  @CsvSource({
    "true, false, false, true",
    "false, false, false, false",
    "true, true, false, false",
    "true, false, true, false"
  })
  @DisplayName("a piece is thrown only from a body that is drawn, and never on gore Off")
  void thrown(
      final boolean look, final boolean invisible, final boolean hidden, final boolean expected) {
    assertEquals(expected, PieceThrow.thrown(look, invisible, hidden));
  }

  @ParameterizedTest(name = "blow {0}, outward ({1}, {2}) -> ({3}, {4})")
  @CsvSource({
    "0, -1, 0, 0.18, 0",
    "90, -1, 0, 0, 0.18",
    "180, 0, 1, -0.18, 0",
    "NaN, -1, 0, -0.18, 0",
    "NaN, 0, 3, 0, 0.18",
    "NaN, 0, 0, 0, 0"
  })
  @DisplayName(
      "a piece flies the way the blow went, else straight out from the wound, and"
          + " always a little up")
  void velocity(
      final float yaw, final double outX, final double outZ, final double x, final double z) {
    final Vec3d thrown =
        PieceThrow.velocity(yaw, new Vec3d(outX, 0.5, outZ), new Vec3d(0.0, 0.0, 0.0));
    assertEquals(x, thrown.x, 1.0e-6);
    assertEquals(PieceThrow.LIFT, thrown.y, 1.0e-6);
    assertEquals(z, thrown.z, 1.0e-6);
  }

  @ParameterizedTest(name = "body moving ({0}, {1}, {2})")
  @CsvSource({"0.2, 0, 0", "0, -0.1, 0.3"})
  @DisplayName("a piece keeps the speed of the body it came from")
  void carries(final double x, final double y, final double z) {
    final Vec3d still = PieceThrow.velocity(0.0F, Vec3d.ZERO, Vec3d.ZERO);
    final Vec3d moving = PieceThrow.velocity(0.0F, Vec3d.ZERO, new Vec3d(x, y, z));
    assertEquals(new Vec3d(x, y, z).distanceTo(moving.subtract(still)), 0.0, 1.0e-9);
  }
}
