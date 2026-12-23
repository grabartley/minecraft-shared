package com.grahambartley.shared.guns.client;

final class ShownTime {

  static final int MOST_TICKS_A_FRAME = 10;
  private static final float UNSEEN = -1.0F;

  private final int ticks;
  private float firstSeen = UNSEEN;
  private int waited;
  private int age;

  ShownTime(final int ticks) {
    this.ticks = ticks;
  }

  void tick() {
    if (seen()) {
      age++;
    } else {
      waited++;
    }
  }

  void see(final float tickDelta) {
    if (!seen()) {
      firstSeen = tickDelta;
    }
  }

  float share(final float tickDelta) {
    return seen() ? Math.clamp((age + tickDelta - firstSeen) / ticks, 0.0F, 1.0F) : 0.0F;
  }

  boolean over(final float tickDelta) {
    return seen() ? share(tickDelta) >= 1.0F : waited > MOST_TICKS_A_FRAME;
  }

  private boolean seen() {
    return firstSeen >= 0.0F;
  }
}
