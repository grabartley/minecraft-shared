package com.grahambartley.shared.awareness.client.sound;

public final class ToneSwitch {

  public static final int RETRY_TICKS = 20;

  public enum Step {
    NOTHING,
    START,
    STOP
  }

  private boolean on;
  private long startedAt;

  public Step next(final boolean wanted, final boolean playing, final long now) {
    if (!wanted) {
      if (!on) {
        return Step.NOTHING;
      }
      on = false;
      return Step.STOP;
    }
    if (on && (playing || now - startedAt < RETRY_TICKS)) {
      return Step.NOTHING;
    }
    on = true;
    startedAt = now;
    return Step.START;
  }

  public void reset() {
    on = false;
  }
}
