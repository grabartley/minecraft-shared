package com.grahambartley.shared.guns.rule;

public final class Breath {

  private int held;
  private int recovering;
  private boolean released = true;

  public boolean tick(final boolean wanted, final int breathTicks, final int recoveryTicks) {
    if (recovering > 0) {
      recovering--;
    }
    if (!wanted) {
      if (held > 0) {
        recovering = recovery(held, breathTicks, recoveryTicks);
        held = 0;
      }
      released = true;
      return false;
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

  static int recovery(final int held, final int breathTicks, final int recoveryTicks) {
    if (breathTicks <= 0) {
      return recoveryTicks;
    }
    return (int) Math.ceil(recoveryTicks * Math.min(1.0, held / (double) breathTicks));
  }

  public boolean holding() {
    return held > 0;
  }

  public int recovering() {
    return recovering;
  }

  public void reset() {
    held = 0;
    recovering = 0;
    released = true;
  }
}
