package com.grahambartley.shared.awareness.client.look;

import com.grahambartley.shared.awareness.level.AwarenessLevel;
import org.joml.Vector2f;

public final class WedgeGeometry {

  public static final float RING_RADIUS = 36.0F;
  public static final float BASE_WIDTH = 12.0F;
  public static final float MIN_LENGTH = 6.0F;
  public static final float GROWTH = 12.0F;
  public static final float CHEVRON_AT = 0.4F;
  private static final float FULL = (float) AwarenessLevel.MAX;

  private WedgeGeometry() {}

  public static float length(final float value) {
    return MIN_LENGTH + GROWTH * Math.clamp(value, 0.0F, FULL) / FULL;
  }

  public static float worldYaw(final double dx, final double dz) {
    return (float) Math.toDegrees(Math.atan2(-dx, dz));
  }

  public static float relativeYaw(final float worldYaw, final float cameraYaw) {
    return EasedValue.wrap(worldYaw - cameraYaw);
  }

  public static Triangle wedge(
      final float centreX, final float centreY, final float yawDegrees, final float length) {
    final double radians = Math.toRadians(yawDegrees);
    final float outX = (float) Math.sin(radians);
    final float outY = (float) -Math.cos(radians);
    final float acrossX = -outY;
    final float acrossY = outX;
    final float baseX = centreX + outX * RING_RADIUS;
    final float baseY = centreY + outY * RING_RADIUS;
    final float half = BASE_WIDTH / 2.0F;
    return new Triangle(
        centreX + outX * (RING_RADIUS + length),
        centreY + outY * (RING_RADIUS + length),
        baseX - acrossX * half,
        baseY - acrossY * half,
        baseX + acrossX * half,
        baseY + acrossY * half);
  }

  public static Vector2f chevronCentre(
      final float centreX, final float centreY, final float yawDegrees, final float length) {
    final double radians = Math.toRadians(yawDegrees);
    final float along = RING_RADIUS + length * CHEVRON_AT;
    return new Vector2f(
        centreX + (float) Math.sin(radians) * along, centreY - (float) Math.cos(radians) * along);
  }
}
