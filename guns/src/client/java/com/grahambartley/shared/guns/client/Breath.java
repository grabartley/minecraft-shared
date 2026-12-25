package com.grahambartley.shared.guns.client;

final class Breath {

  private int held;
  private int recovering;
  private int recoveryTicks;
  private boolean released = true;

  boolean tick(final boolean wanted, final int breathTicks, final int recoveryTicks) {
    this.recoveryTicks = recoveryTicks;
    if (!wanted) {
      rest();
      return false;
    }
    if (recovering > 0) {
      recovering--;
    }
    if (held == 0 && (recovering > 0 || !released)) {
      return false;
    }
    released = false;
    if (held >= breathTicks) {
      recovering = recoveryTicks;
      held = 0;
      return false;
    }
    held++;
    return true;
  }

  void rest() {
    if (recovering > 0) {
      recovering--;
    }
    release();
  }

  private void release() {
    if (held > 0) {
      recovering = recoveryTicks;
      held = 0;
    }
    released = true;
  }

  boolean holding() {
    return held > 0;
  }

  int recovering() {
    return recovering;
  }

  void reset() {
    held = 0;
    recovering = 0;
    released = true;
  }
}
