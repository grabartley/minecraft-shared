package com.grahambartley.shared.guns.client;

final class SprintHold {

  private boolean pulled;
  private boolean waiting;
  private boolean offHandUsed;

  void pull() {
    pulled = true;
    waiting = true;
  }

  void release() {
    pulled = false;
  }

  void offHandUsed(final boolean loaded) {
    offHandUsed = loaded;
  }

  void offHandLeft() {
    offHandUsed = false;
  }

  boolean pulled() {
    return pulled;
  }

  void tick(final boolean controls, final boolean ready, final boolean offHandHeld) {
    offHandUsed &= offHandHeld;
    if (waiting && (!controls || ready)) {
      waiting = false;
    }
  }

  boolean holds(final boolean controls, final boolean ready) {
    return offHandUsed || controls && (pulled || waiting && !ready);
  }

  void reset() {
    pulled = false;
    waiting = false;
    offHandUsed = false;
  }
}
