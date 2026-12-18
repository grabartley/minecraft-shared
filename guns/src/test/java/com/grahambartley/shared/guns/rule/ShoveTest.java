package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShoveTest {

  @ParameterizedTest(name = "{0} blocks")
  @CsvSource({"0.3", "0.6", "1.5", "0"})
  @DisplayName("a push slides a body on the ground the asked distance before friction stops it")
  void slidesTheDistance(final double blocks) {
    double speed = Shove.speed(blocks);
    double travelled = 0.0;
    for (int tick = 0; tick < 200; tick++) {
      travelled += speed;
      speed *= Shove.GROUND_DRAG;
    }
    assertEquals(blocks, travelled, 1.0E-6);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"-1, 0", "0, 0"})
  @DisplayName("a push of no distance has no speed")
  void noPush(final double blocks, final double speed) {
    assertEquals(speed, Shove.speed(blocks), 1.0E-9);
  }

  @ParameterizedTest(name = "heading ({0}, {1}, {2})")
  @CsvSource({"1, 0, 0", "0, 5, 1", "-3, -2, 4", "0, 1, 0"})
  @DisplayName("a push is level and along the heading, and straight up pushes nothing")
  void level(final double x, final double y, final double z) {
    final Vec3d push = Shove.along(new Vec3d(x, y, z), 1.5);
    assertEquals(0.0, push.y);
    if (x == 0 && z == 0) {
      assertEquals(Vec3d.ZERO, push);
    } else {
      assertEquals(Shove.speed(1.5), push.length(), 1.0E-9);
      assertEquals(Math.signum(x), Math.signum(push.x));
      assertEquals(Math.signum(z), Math.signum(push.z));
    }
  }

  @ParameterizedTest(name = "{0} blocks after a hop of {1}")
  @CsvSource({"1.5, 0.4", "1.5, 0.0", "0.6, 0.4", "3, 0.2"})
  @DisplayName("a body knocked into a hop lands and slides only the asked distance")
  void hopsTheDistance(final double blocks, final double lift) {
    final Vec3d launch = Shove.launched(new Vec3d(0, 0, -1), blocks, lift);
    double speed = -launch.z;
    double rise = launch.y;
    double height = 0.0;
    boolean airborne = lift > 0.0;
    boolean grounded = true;
    double travelled = 0.0;
    for (int tick = 0; tick < 400; tick++) {
      travelled += speed;
      final double drag = grounded ? 0.546 : 0.91;
      if (airborne) {
        height += rise;
        rise = (rise - 0.08) * 0.98;
        airborne = height > 0.0;
      }
      grounded = !airborne;
      speed *= drag;
    }
    assertEquals(blocks, travelled, 1.0E-3);
    assertEquals(lift, launch.y, 1.0E-9);
  }
}
