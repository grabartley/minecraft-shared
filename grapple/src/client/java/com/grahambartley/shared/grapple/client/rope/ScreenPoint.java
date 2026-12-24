package com.grahambartley.shared.grapple.client.rope;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

record ScreenPoint(float x, float y, float depth) {

  private static final float NEAR = -1.0F;
  private static final float FAR = 1.0F;

  static ScreenPoint of(final Vector4fc projected) {
    return new ScreenPoint(
        projected.x() / projected.w(), projected.y() / projected.w(), projected.w());
  }

  Vector3f under(final Matrix4fc worldToScreen, final Vector3fc forward) {
    final Matrix4f screenToWorld = new Matrix4f(worldToScreen).invert();
    final Vector3f near = at(screenToWorld, NEAR);
    final Vector3f ray = at(screenToWorld, FAR).sub(near);
    return near.fma((depth - near.dot(forward)) / ray.dot(forward), ray);
  }

  private Vector3f at(final Matrix4fc screenToWorld, final float z) {
    final Vector4f point = screenToWorld.transform(new Vector4f(x, y, z, 1.0F));
    return new Vector3f(point.x, point.y, point.z).div(point.w);
  }
}
