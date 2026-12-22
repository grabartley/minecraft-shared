package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VolleyTest {

  private static final Vec3d EYE = new Vec3d(0.0, 1.6, 0.0);

  @Test
  @DisplayName("a volley's tracers start short of the nearest place a pellet stopped")
  void nearest() {
    final Vec3d close = new Vec3d(0.1, 1.6, 0.6);
    assertEquals(close, Volley.nearest(EYE, List.of(new Vec3d(0.0, 1.0, 9.0), close)));
  }

  @Test
  @DisplayName("a volley with no pellets stops where it started")
  void none() {
    assertEquals(EYE, Volley.nearest(EYE, List.of()));
  }
}
