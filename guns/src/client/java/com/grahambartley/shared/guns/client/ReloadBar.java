package com.grahambartley.shared.guns.client;

final class ReloadBar {

  static final int GRACE_TICKS = 20;

  private boolean active;
  private float from;
  private float to;
  private int ticks;
  private int age;

  void step(final int stepsLeft, final int stepTicks) {
    from = active ? to : 0.0F;
    to = from + (1.0F - from) / Math.max(1, stepsLeft);
    ticks = Math.max(1, stepTicks);
    age = 0;
    active = true;
  }

  void end() {
    active = false;
  }

  void tick() {
    if (active && ++age > ticks + GRACE_TICKS) {
      end();
    }
  }

  boolean active() {
    return active;
  }

  float share(final float tickDelta) {
    return active ? from + (to - from) * Math.min(1.0F, (age + tickDelta) / ticks) : 0.0F;
  }
}
