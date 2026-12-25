package com.grahambartley.shared.guns.client;

final class SprintHold {

  private boolean pulled;
  private boolean waiting;

  static boolean offHandRises(final boolean use, final boolean sprinting, final float recovery) {
    return use && !sprinting && recovery > 0.0F;
  }

  void pull() {
    pulled = true;
    waiting = true;
  }

  void release() {
    pulled = false;
  }

  boolean pulled() {
    return pulled;
  }

  void tick(final boolean controls, final boolean ready) {
    if (waiting && (!controls || ready)) {
      waiting = false;
    }
  }

  boolean holds(final boolean controls, final boolean ready) {
    return controls && (pulled || waiting && !ready);
  }

  void reset() {
    pulled = false;
    waiting = false;
  }
}
