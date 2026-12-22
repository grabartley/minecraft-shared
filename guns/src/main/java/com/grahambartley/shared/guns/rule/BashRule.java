package com.grahambartley.shared.guns.rule;

public final class BashRule {

  public static final int COOLDOWN_TICKS = 20;
  public static final double TWO_HANDED_DAMAGE = 4.0;

  private BashRule() {}

  public static boolean ready(final long now, final long lastBash) {
    return now - lastBash >= COOLDOWN_TICKS;
  }
}
