package com.grahambartley.shared.guns.client;

final class SprintHold {

  private boolean pulled;
  private boolean waiting;
  private boolean offHandHolds;

  void pull() {
    pulled = true;
    waiting = true;
  }

  void release() {
    pulled = false;
  }

  void offHand(final boolean holds) {
    offHandHolds = holds;
  }

  boolean pulled() {
    return pulled;
  }

  void tick(final boolean controls, final boolean ready, final boolean offHandHeld) {
    offHandHolds &= offHandHeld;
    if (waiting && (!controls || ready)) {
      waiting = false;
    }
  }

  boolean holds(final boolean controls, final boolean ready) {
    return offHandHolds || controls && (pulled || waiting && !ready);
  }

  void reset() {
    pulled = false;
    waiting = false;
    offHandHolds = false;
  }
}
