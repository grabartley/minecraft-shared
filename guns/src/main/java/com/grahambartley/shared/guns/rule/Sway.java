package com.grahambartley.shared.guns.rule;

public final class Sway {

  public record Offset(double yaw, double pitch) {}

  public static final double SCOPE_ZOOM = 4.0;
  static final int PERIOD_TICKS = 80;

  private Sway() {}

  public static boolean scoped(final double zoom) {
    return zoom >= SCOPE_ZOOM;
  }

  public static Offset at(final long tick, final double amplitude) {
    final double turn = 2.0 * Math.PI * Math.floorMod(tick, PERIOD_TICKS) / PERIOD_TICKS;
    return new Offset(amplitude * Math.sin(turn), amplitude * 0.5 * Math.sin(2.0 * turn));
  }

  public static Offset step(final long tick, final double amplitude) {
    final Offset now = at(tick, amplitude);
    final Offset before = at(tick - 1, amplitude);
    return new Offset(now.yaw() - before.yaw(), now.pitch() - before.pitch());
  }
}
