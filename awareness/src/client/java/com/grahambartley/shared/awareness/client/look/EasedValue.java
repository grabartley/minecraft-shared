package com.grahambartley.shared.awareness.client.look;

public final class EasedValue {

  public static final float TICKS = 4.0F;
  private static final float SAME_ANGLE = 1.0e-3F;

  private final boolean angle;
  private float from;
  private float target;
  private float since;

  private EasedValue(final float start, final boolean angle) {
    this.angle = angle;
    this.from = start;
    this.target = start;
  }

  public static EasedValue of(final float start) {
    return new EasedValue(start, false);
  }

  public static EasedValue angle(final float startDegrees) {
    return new EasedValue(startDegrees, true);
  }

  public void aim(final float next, final float now) {
    if (angle ? Math.abs(wrap(next - target)) < SAME_ANGLE : next == target) {
      return;
    }
    final float current = at(now);
    final float aimed = angle ? current + wrap(next - current) : next;
    from = current;
    target = aimed;
    since = now;
  }

  public float at(final float now) {
    return from + (target - from) * easeOut((now - since) / TICKS);
  }

  static float wrap(final float degrees) {
    float wrapped = degrees % 360.0F;
    if (wrapped >= 180.0F) {
      wrapped -= 360.0F;
    }
    if (wrapped < -180.0F) {
      wrapped += 360.0F;
    }
    return wrapped;
  }

  static float easeOut(final float progress) {
    final float clamped = Math.clamp(progress, 0.0F, 1.0F);
    final float rest = 1.0F - clamped;
    return 1.0F - rest * rest * rest;
  }
}
