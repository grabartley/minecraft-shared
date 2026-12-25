package com.grahambartley.shared.guns.client;

final class SprintHold {

  private boolean pulled;
  private boolean waiting;
  private boolean offHandRises;

  void pull() {
    pulled = true;
    waiting = true;
  }

  void release() {
    pulled = false;
  }

  void offHandUsed(final boolean refused) {
    offHandRises = refused;
  }

  boolean pulled() {
    return pulled;
  }

  void tick(final boolean controls, final boolean ready, final boolean offHandHeld) {
    offHandRises &= offHandHeld;
    if (waiting && (!controls || ready)) {
      waiting = false;
    }
  }

  boolean holds(final boolean controls, final boolean ready) {
    return offHandRises || controls && (pulled || waiting && !ready);
  }

  void reset() {
    pulled = false;
    waiting = false;
    offHandRises = false;
  }
}
