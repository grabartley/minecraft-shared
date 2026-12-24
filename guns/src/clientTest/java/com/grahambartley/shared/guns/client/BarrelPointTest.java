package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BarrelPointTest {

  private static Matrix4f view(final double degrees) {
    return new Matrix4f().perspective((float) Math.toRadians(degrees), 1.78F, 0.05F, 100.0F);
  }

  private static Vector3f screen(final Matrix4f view, final Vector3f at) {
    final Vector4f shown = view.transform(new Vector4f(at, 1.0F));
    return new Vector3f(shown.x, shown.y, shown.z).div(shown.w);
  }

  @Test
  @DisplayName(
      "a barrel drawn in the hand's view lands on the same spot of the screen in the world's")
  void sameSpot() {
    final Matrix4f hand = view(70.0);
    final Matrix4f world = view(110.0);
    final Vector3f barrel = new Vector3f(0.4F, -0.3F, -1.1F);
    final Vector3f inWorld =
        BarrelPoint.inWorld(barrel, new Vector3f(0.0F, 0.0F, -1.0F), hand.m11(), world.m11());
    assertTrue(screen(hand, barrel).equals(screen(world, inWorld), 1.0E-5F));
  }

  @Test
  @DisplayName("a barrel stays put when both views are the same")
  void sameView() {
    final Vector3f barrel = new Vector3f(0.4F, -0.3F, 1.1F);
    final Vector3f forward = new Vector3f(1.0F, 0.0F, 1.0F).normalize();
    final Vector3f inWorld = BarrelPoint.inWorld(barrel, forward, 1.4F, 1.4F);
    assertEquals(0.0F, inWorld.distance(barrel), 1.0E-6F);
  }
}
