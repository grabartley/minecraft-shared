package com.grahambartley.shared.guns.rule;

public record Shake(float degrees, int ticks) {

  public static final double MOST = 3.0;
  static final double RECOIL_SHARE = 0.1;
  static final int SHOT_TICKS = 6;
  static final int BLAST_TICKS = 14;
  static final double BLOCKS_PER_POWER = 6.0;

  public static Shake shot(final double recoil, final double scale) {
    return new Shake((float) Math.min(MOST, recoil * scale * RECOIL_SHARE), SHOT_TICKS);
  }

  public static Shake blast(final double distance, final double power) {
    final double reach = power * BLOCKS_PER_POWER;
    final double share = reach <= 0.0 ? 0.0 : Math.clamp(1.0 - distance / reach, 0.0, 1.0);
    return new Shake((float) (MOST * share), BLAST_TICKS);
  }

  public boolean still() {
    return degrees <= 0.0F;
  }
}
