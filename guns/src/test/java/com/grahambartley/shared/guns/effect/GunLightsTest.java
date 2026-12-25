package com.grahambartley.shared.guns.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunLightsTest {

  private static final Vec3d EYE = new Vec3d(0.5, 1.5, 0.5);
  private static final Vec3d WALL = new Vec3d(5.0, 1.5, 0.5);

  @ParameterizedTest(name = "free up to {0}: lights {1}")
  @CsvSource({"9, 5", "4, 4", "2, 2", "0, 0"})
  @DisplayName("the light sits in the free space nearest to what it falls on")
  void spot(final int freeTo, final int lit) {
    assertEquals(
        Optional.of(new BlockPos(lit, 1, 0)),
        GunLights.spot(EYE, WALL, pos -> pos.getX() <= freeTo));
  }

  @Test
  @DisplayName("a light with no free space on its way lights nothing")
  void none() {
    assertEquals(Optional.empty(), GunLights.spot(EYE, WALL, pos -> false));
  }
}
