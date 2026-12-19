package com.grahambartley.shared.awareness.level;

import java.util.EnumSet;
import java.util.Set;

public enum Crossing {
  NOTICED,
  HALF_WAY,
  ALERTED;

  public static Set<Crossing> between(final double before, final double after) {
    final EnumSet<Crossing> crossed = EnumSet.noneOf(Crossing.class);
    if (before <= 0.0 && after > 0.0) {
      crossed.add(NOTICED);
    }
    if (before < AwarenessLevel.HALF && after >= AwarenessLevel.HALF) {
      crossed.add(HALF_WAY);
    }
    if (before < AwarenessLevel.MAX && after >= AwarenessLevel.MAX) {
      crossed.add(ALERTED);
    }
    return crossed;
  }
}
