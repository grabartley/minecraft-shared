package com.grahambartley.shared.grapple.client.rope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RopeStartTest {

  private static final Matrix4f LOOKING =
      new Matrix4f().rotateX(0.4F).rotateY((float) Math.PI + 0.7F);
  private static final Vector3f FORWARD =
      new Matrix4f(LOOKING).invert().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
  private static final Matrix4f BOBBING =
      new Matrix4f().translate(0.03F, -0.05F, 0.0F).rotateZ(0.02F).rotateX(0.03F);

  private static Matrix4f lens(final float degrees) {
    return new Matrix4f().perspective((float) Math.toRadians(degrees), 16.0F / 9.0F, 0.05F, 512.0F);
  }

  private static Vector4f project(final Matrix4f view, final Vector3f point) {
    return view.transform(new Vector4f(point, 1.0F));
  }

  @Test
  @DisplayName("a point seen through the world's own lens comes back where it was")
  void sameLens() {
    final Matrix4f world = lens(70.0F).mul(LOOKING);
    final Vector3f point = new Vector3f(FORWARD).mul(0.8F).add(new Vector3f(0.1F, -0.3F, 0.05F));
    final Vector3f back = RopeStart.ScreenPoint.of(project(world, point)).under(world, FORWARD);
    assertEquals(0.0F, back.distance(point), 1.0e-3F);
  }

  @Test
  @DisplayName("a point in the hand is put under the same pixel at another field of view")
  void anotherLens() {
    final Matrix4f hand = lens(70.0F).mul(BOBBING);
    final Matrix4f world = lens(110.0F).mul(BOBBING).mul(LOOKING);
    final Vector4f held = project(hand, new Vector3f(0.4F, -0.35F, -0.8F));
    final Vector3f placed = RopeStart.ScreenPoint.of(held).under(world, FORWARD);
    final Vector4f seen = project(world, placed);
    assertEquals(held.x / held.w, seen.x / seen.w, 1.0e-3F);
    assertEquals(held.y / held.w, seen.y / seen.w, 1.0e-3F);
    assertEquals(held.w, placed.dot(FORWARD), 1.0e-3F);
  }
}
