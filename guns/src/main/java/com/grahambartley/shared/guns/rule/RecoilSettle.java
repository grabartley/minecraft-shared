package com.grahambartley.shared.guns.rule;

public final class RecoilSettle {

  private static final class Axis {
    private float pending;
    private float owed;
    private float step;

    private void kick(final float degrees, final int settleTicks) {
      pending += degrees;
      owed += degrees;
      step = settleTicks > 0 ? owed / settleTicks : owed;
    }

    private float change() {
      if (pending != 0.0F) {
        final float kicked = pending;
        pending = 0.0F;
        return kicked;
      }
      if (owed == 0.0F) {
        return 0.0F;
      }
      final float back = Math.signum(owed) * Math.min(Math.abs(step), Math.abs(owed));
      owed -= back;
      return -back;
    }

    private void reset() {
      pending = 0.0F;
      owed = 0.0F;
      step = 0.0F;
    }
  }

  private final Axis pitch = new Axis();
  private final Axis yaw = new Axis();

  public void kick(final float degrees, final int settleTicks) {
    kick(new RecoilKick(degrees, 0.0F), settleTicks);
  }

  public void kick(final RecoilKick kick, final int settleTicks) {
    pitch.kick(-kick.up(), settleTicks);
    yaw.kick(kick.side(), settleTicks);
  }

  public float pitchChange() {
    return pitch.change();
  }

  public float yawChange() {
    return yaw.change();
  }

  public void reset() {
    pitch.reset();
    yaw.reset();
  }
}
