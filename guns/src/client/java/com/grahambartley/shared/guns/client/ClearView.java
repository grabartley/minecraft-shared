package com.grahambartley.shared.guns.client;

import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

final class ClearView {

  static final float EDGE = 1.0F / 3.0F;

  private ClearView() {}

  static boolean covers(
      final Matrix4fc toScreen, final Vector3fc at, final Quaternionfc facing, final float half) {
    float left = Float.POSITIVE_INFINITY;
    float right = Float.NEGATIVE_INFINITY;
    float bottom = Float.POSITIVE_INFINITY;
    float top = Float.NEGATIVE_INFINITY;
    for (int corner = 0; corner < 4; corner++) {
      final Vector3f place =
          facing
              .transform(
                  new Vector3f((corner & 1) == 0 ? -half : half, corner < 2 ? -half : half, 0.0F))
              .add(at);
      final Vector4f shown = toScreen.transform(new Vector4f(place, 1.0F));
      if (shown.w <= 0.0F) {
        return true;
      }
      left = Math.min(left, shown.x / shown.w);
      right = Math.max(right, shown.x / shown.w);
      bottom = Math.min(bottom, shown.y / shown.w);
      top = Math.max(top, shown.y / shown.w);
    }
    return left < EDGE && right > -EDGE && bottom < EDGE && top > -EDGE;
  }
}
