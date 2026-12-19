package com.grahambartley.shared.awareness.client.hud;

import java.util.Optional;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ScreenProjection {

  private ScreenProjection() {}

  public static Optional<Vector2f> project(
      final Matrix4f projection,
      final Matrix4f view,
      final Vector3f fromCamera,
      final float width,
      final float height) {
    final Vector4f clip = new Vector4f(fromCamera, 1.0F);
    view.transform(clip);
    projection.transform(clip);
    if (clip.w <= 0.0F) {
      return Optional.empty();
    }
    final float x = clip.x / clip.w;
    final float y = clip.y / clip.w;
    return Optional.of(new Vector2f((x + 1.0F) * 0.5F * width, (1.0F - y) * 0.5F * height));
  }
}
