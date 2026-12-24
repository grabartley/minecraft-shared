package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClientPhysicsTest {

  private static final double CLOSE = 1.0E-6;

  @ParameterizedTest(name = "on the ground: {0}, slipperiness {1}: keeps {2}")
  @CsvSource({"true, 0.6, 0.546", "true, 0.98, 0.8918", "false, 0.6, 0.91", "false, 0.98, 0.91"})
  @DisplayName("the ground slows a player by its slipperiness, and the air ignores the block below")
  void drag(boolean onGround, float slipperiness, double kept) {
    assertEquals(kept, ClientPhysics.drag(onGround, slipperiness), CLOSE);
  }

  @ParameterizedTest(name = "rising {0} at amplifier {1}: rises {2}")
  @CsvSource({"0.0, 0, 0.01", "0.0, 1, 0.02", "0.05, 0, 0.05", "-0.5, 0, -0.39"})
  @DisplayName("levitation closes a fifth of the way to its own speed each tick")
  void levitation(double rise, int amplifier, double next) {
    assertEquals(next, ClientPhysics.levitated(rise, amplifier), CLOSE);
  }

  @ParameterizedTest(name = "gravity {0}, rising {1}, slow falling {2}: {3}")
  @CsvSource({
    "0.08, -0.1, false, 0.08",
    "0.08, -0.1, true, 0.01",
    "0.08, 0.0, true, 0.01",
    "0.08, 0.1, true, 0.08",
    "0.005, -0.1, true, 0.005"
  })
  @DisplayName("slow falling only weakens gravity on the way down")
  void slowFalling(double gravity, double rise, boolean slowFalling, double expected) {
    assertEquals(expected, ClientPhysics.fallGravity(gravity, rise, slowFalling), CLOSE);
  }

  @ParameterizedTest(name = "moved {0}, {1}, {2}: keeps {3}, {4}, {5}")
  @CsvSource({
    "0.5, 0.4, -0.3, 0.5, 0.4, -0.3",
    "0.2, 0.4, -0.3, 0.0, 0.4, -0.3",
    "0.5, 0.1, -0.3, 0.5, 0.0, -0.3",
    "0.5, 0.4, -0.1, 0.5, 0.4, 0.0"
  })
  @DisplayName("a block in the way takes all the speed along its axis and none of the rest")
  void blocked(double x, double y, double z, double keptX, double keptY, double keptZ) {
    assertEquals(
        new Vec3d(keptX, keptY, keptZ),
        ClientPhysics.unblocked(new Vec3d(0.5, 0.4, -0.3), new Vec3d(x, y, z)));
  }

  @Test
  @DisplayName("a speed too small to see becomes a standstill")
  void settles() {
    assertEquals(
        new Vec3d(0.0, 0.003, -0.5), ClientPhysics.settled(new Vec3d(-0.0029, 0.003, -0.5)));
  }
}
