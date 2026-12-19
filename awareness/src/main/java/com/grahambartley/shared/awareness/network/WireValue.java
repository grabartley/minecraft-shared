package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.level.AwarenessLevel;

public final class WireValue {

  private WireValue() {}

  public static int of(final double value) {
    if (!(value > 0.0)) {
      return 0;
    }
    return (int) Math.max(1.0, Math.floor(Math.min(value, AwarenessLevel.MAX)));
  }
}
