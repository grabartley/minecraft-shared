package com.grahambartley.shared.awareness.level;

public enum AwarenessState {
  CALM,
  SUSPICIOUS,
  SEARCHING,
  ALERTED;

  public static AwarenessState byOrdinal(final int ordinal) {
    final AwarenessState[] states = values();
    if (ordinal < 0 || ordinal >= states.length) {
      throw new IllegalArgumentException("No awareness state " + ordinal);
    }
    return states[ordinal];
  }
}
