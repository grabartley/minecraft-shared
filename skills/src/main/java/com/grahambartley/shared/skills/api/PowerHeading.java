package com.grahambartley.shared.skills.api;

public enum PowerHeading {
  NONE,
  FORWARD,
  BACK,
  LEFT,
  RIGHT;

  public static PowerHeading of(
      final boolean forward, final boolean back, final boolean left, final boolean right) {
    if (forward != back) {
      return forward ? FORWARD : BACK;
    }
    if (left != right) {
      return left ? LEFT : RIGHT;
    }
    return NONE;
  }
}
