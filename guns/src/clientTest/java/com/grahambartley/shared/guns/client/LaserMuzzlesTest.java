package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LaserMuzzlesTest {

  private static final int HOLDER = 7;

  private static void draw(
      final int holder, final Hand hand, final boolean ownView, final float x) {
    LaserMuzzles.remember(holder, hand, ownView, () -> new Vector3f(x, 0.0F, 0.0F));
  }

  private static Optional<Vec3d> at(final double x) {
    return Optional.of(new Vec3d(x, 0.0, 0.0));
  }

  @AfterEach
  void forget() {
    LaserMuzzles.forget();
  }

  @Test
  @DisplayName("each holder, hand and view keeps its own barrel")
  void keptApart() {
    draw(HOLDER, Hand.MAIN_HAND, false, 1.0F);
    draw(HOLDER, Hand.MAIN_HAND, true, 2.0F);
    draw(HOLDER, Hand.OFF_HAND, false, 3.0F);
    draw(HOLDER + 1, Hand.MAIN_HAND, false, 4.0F);
    assertEquals(at(1.0), LaserMuzzles.fromCamera(HOLDER, Hand.MAIN_HAND, false));
    assertEquals(at(2.0), LaserMuzzles.fromCamera(HOLDER, Hand.MAIN_HAND, true));
    assertEquals(at(3.0), LaserMuzzles.fromCamera(HOLDER, Hand.OFF_HAND, false));
    assertEquals(at(4.0), LaserMuzzles.fromCamera(HOLDER + 1, Hand.MAIN_HAND, false));
  }

  @Test
  @DisplayName("a gun drawn twice in a frame keeps the last place it was drawn")
  void lastDrawn() {
    draw(HOLDER, Hand.MAIN_HAND, false, 1.0F);
    draw(HOLDER, Hand.MAIN_HAND, false, 5.0F);
    assertEquals(at(5.0), LaserMuzzles.fromCamera(HOLDER, Hand.MAIN_HAND, false));
  }

  @Test
  @DisplayName("a gun that was not drawn this frame has no barrel")
  void notDrawn() {
    draw(HOLDER, Hand.MAIN_HAND, false, 1.0F);
    assertEquals(Optional.empty(), LaserMuzzles.fromCamera(HOLDER, Hand.MAIN_HAND, true));
    LaserMuzzles.forget();
    assertEquals(Optional.empty(), LaserMuzzles.fromCamera(HOLDER, Hand.MAIN_HAND, false));
  }
}
