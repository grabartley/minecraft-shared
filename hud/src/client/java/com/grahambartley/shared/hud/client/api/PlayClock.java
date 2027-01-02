package com.grahambartley.shared.hud.client.api;

import java.util.function.LongSupplier;

public final class PlayClock {

  private static final double MILLIS_PER_SECOND = 1000.0;

  private final LongSupplier millis;
  private long lastSeen;
  private long played;

  public PlayClock(final LongSupplier millis) {
    this.millis = millis;
    lastSeen = millis.getAsLong();
  }

  public void restart() {
    lastSeen = millis.getAsLong();
    played = 0;
  }

  public void advance(final boolean paused) {
    final long now = millis.getAsLong();
    if (!paused) {
      played += now - lastSeen;
    }
    lastSeen = now;
  }

  public double seconds() {
    return played / MILLIS_PER_SECOND;
  }
}
