package com.grahambartley.shared.awareness.api;

public record ViewCone(double halfWidth, double halfHeight) {

  public static final ViewCone EYES = new ViewCone(80.0, 60.0);
  public static final ViewCone LENS = new ViewCone(30.0, 30.0);

  private static final double WIDEST = 180.0;
  private static final double TALLEST = 90.0;

  public ViewCone {
    if (!(halfWidth >= 0.0 && halfWidth <= WIDEST)) {
      throw new IllegalArgumentException("Half width must be 0 to 180 degrees: " + halfWidth);
    }
    if (!(halfHeight >= 0.0 && halfHeight <= TALLEST)) {
      throw new IllegalArgumentException("Half height must be 0 to 90 degrees: " + halfHeight);
    }
  }

  public boolean contains(final double yawOff, final double pitchOff) {
    return Math.abs(yawOff) <= halfWidth && Math.abs(pitchOff) <= halfHeight;
  }
}
