package com.grahambartley.shared.awareness.client.look;

public enum Chevron {
  NONE,
  UP,
  DOWN;

  public static final double LIMIT = 4.0;

  public static Chevron of(final double watcherEyesAbovePlayerEyes) {
    if (watcherEyesAbovePlayerEyes > LIMIT) {
      return UP;
    }
    if (watcherEyesAbovePlayerEyes < -LIMIT) {
      return DOWN;
    }
    return NONE;
  }
}
