package com.grahambartley.shared.guns.rule;

public final class RecoilSettle {

  private float pending;
  private float owed;
  private float step;

  public void kick(final float degrees, final int settleTicks) {
    pending += degrees;
    owed += degrees;
    step = settleTicks > 0 ? owed / settleTicks : owed;
  }

  public float pitchChange() {
    if (pending > 0.0F) {
      final float up = -pending;
      pending = 0.0F;
      return up;
    }
    if (owed <= 0.0F) {
      return 0.0F;
    }
    final float back = Math.min(step, owed);
    owed -= back;
    return back;
  }

  public void reset() {
    pending = 0.0F;
    owed = 0.0F;
    step = 0.0F;
  }
}
