package com.grahambartley.shared.guns.rule;

public final class GunBars {

  public static final int MARKS = 5;
  public static final int BAR_WIDTH = 13;

  private GunBars() {}

  public static int marks(final int charge, final int chargeShots) {
    if (charge <= 0 || chargeShots <= 0) {
      return 0;
    }
    return Math.min(MARKS, (int) Math.ceil(MARKS * charge / (double) chargeShots));
  }

  public static int wornWidth(final double share) {
    return (int) Math.round(BAR_WIDTH * Math.clamp(share, 0.0, 1.0));
  }
}
