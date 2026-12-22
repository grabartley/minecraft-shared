package com.grahambartley.shared.guns.client;

final class SprintHold {

  private boolean pulled;
  private boolean waiting;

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
