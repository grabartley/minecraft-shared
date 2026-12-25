package com.grahambartley.shared.gore.client.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.api.Spray;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class BloodFxTest {

  @ParameterizedTest(name = "{2} drops with gore {0}, particles {1}: {3} drops, {4}")
  @CsvSource({
    "FULL, ALL, 8, 8, FRESH",
    "FULL, DECREASED, 8, 4, FRESH",
    "REDUCED, ALL, 8, 4, DRIED",
    "REDUCED, DECREASED, 8, 2, DRIED",
    "FULL, ALL, 32, 32, FRESH",
    "REDUCED, DECREASED, 32, 8, DRIED",
    "FULL, ALL, 14, 14, FRESH",
    "REDUCED, DECREASED, 14, 3, DRIED",
    "REDUCED, DECREASED, 2, 1, DRIED",
    "FULL, ALL, 40, 40, FRESH",
    "REDUCED, DECREASED, 40, 10, DRIED",
    "OFF, ALL, 40, 0, HIDDEN",
    "OFF, ALL, 32, 0, HIDDEN",
    "FULL, MINIMAL, 32, 0, HIDDEN"
  })
  @DisplayName("the gore option and the vanilla particles setting both cut the spray down")
  void follows(
      final GoreLevel gore,
      final ParticlesMode particles,
      final int sprayed,
      final int drops,
      final SplatterLook look) {
    final BloodFx.Burst burst =
        BloodFx.Burst.of(gore, particles, new Spray(sprayed, 0.6, 0.2, 0.05, false, 0));
    assertEquals(drops, burst.drops());
    assertEquals(look, burst.look());
  }

  @ParameterizedTest(name = "gore {0}, particles {1}")
  @EnumSource(GoreLevel.class)
  @DisplayName("a spray with no drops, such as a bloodless body's cut, draws nothing")
  void noDropsDrawsNothing(final GoreLevel gore) {
    assertEquals(0, BloodFx.Burst.of(gore, ParticlesMode.ALL, Spray.NONE).drops());
  }

  @Test
  @DisplayName("a lost part and scattered shot leave a pool under the body, a ball does not")
  void pools() {
    assertEquals(1, BloodFx.Burst.of(GoreLevel.FULL, ParticlesMode.ALL, Spray.SEVER).pools());
    assertEquals(1, BloodFx.Burst.of(GoreLevel.FULL, ParticlesMode.ALL, Spray.SCATTER).pools());
    assertEquals(0, BloodFx.Burst.of(GoreLevel.FULL, ParticlesMode.ALL, Spray.SHOT).pools());
  }

  @Test
  @DisplayName("a burst keeps the spray's height, speed, spread and direction")
  void keepsTheSpraysShape() {
    final Spray around = new Spray(32, 0.6, 0.24, 0.1, true, 1);
    final BloodFx.Burst burst =
        BloodFx.Burst.of(GoreLevel.REDUCED, ParticlesMode.DECREASED, around);
    assertEquals(0.6, burst.height());
    assertEquals(0.24, burst.speed());
    assertEquals(0.1, burst.spread());
    assertTrue(burst.allAround());
    assertEquals(1, burst.pools());
  }

  @Test
  @DisplayName(
      "scattered shot sprays more blood, faster and wider than a ball, and leaves it on the floor")
  void scatterOutsprays() {
    final BloodFx.Burst ball = BloodFx.Burst.of(GoreLevel.FULL, ParticlesMode.ALL, Spray.SHOT);
    final BloodFx.Burst shot = BloodFx.Burst.of(GoreLevel.FULL, ParticlesMode.ALL, Spray.SCATTER);
    assertTrue(shot.drops() > ball.drops());
    assertTrue(shot.speed() > ball.speed());
    assertTrue(shot.spread() > ball.spread());
  }

  @ParameterizedTest(name = "yaw {0}, speed {1}, lift {2} -> ({3}, {4}, {5})")
  @CsvSource({
    "0, 0.2, 0.05, 0.2, 0.05, 0",
    "90, 0.2, 0.05, 0, 0.05, 0.2",
    "180, 0.1, 0.0, -0.1, 0.0, 0",
    "-90, 0.3, 0.1, 0, 0.1, -0.3",
    "45, 1.0, 0.0, 0.70711, 0.0, 0.70711"
  })
  @DisplayName("drops fly along the spray yaw at the given speed and lift")
  void velocity(
      final float yaw,
      final double speed,
      final double lift,
      final double x,
      final double y,
      final double z) {
    final Vec3d velocity = BloodFx.velocity(yaw, speed, lift);
    assertEquals(x, velocity.x, 1.0e-3);
    assertEquals(y, velocity.y, 1.0e-9);
    assertEquals(z, velocity.z, 1.0e-3);
  }

  @ParameterizedTest(name = "gore {0}, particles {1}: drawn {2}")
  @CsvSource({
    "FULL, ALL, true",
    "REDUCED, DECREASED, true",
    "OFF, ALL, false",
    "FULL, MINIMAL, false"
  })
  @DisplayName("no blood is drawn with gore off or particles at minimal")
  void drawn(final GoreLevel gore, final ParticlesMode particles, final boolean drawn) {
    assertEquals(drawn, BloodFx.drawn(gore, particles));
  }
}
