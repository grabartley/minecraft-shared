package com.grahambartley.shared.animation.client.api;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record BonePose(
    Quaternionfc rotation,
    Vector3fc position,
    Vector3fc scale,
    float turned,
    float moved,
    float look) {

  public static final BonePose REST =
      new BonePose(
          new Quaternionf(), new Vector3f(), new Vector3f(1.0F, 1.0F, 1.0F), 0.0F, 0.0F, 0.0F);

  public Vector3f angles() {
    return new Matrix3f().rotation(rotation).getEulerAnglesZYX(new Vector3f());
  }

  public BonePose following(final float share) {
    return new BonePose(rotation, position, scale, turned, moved, share);
  }
}
