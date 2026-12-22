package com.grahambartley.shared.guns.rule;

public final class BashRule {

  public static final int COOLDOWN_TICKS = 20;
  public static final double KNOCKBACK = 0.5;
  static final float ONE_HANDED_DAMAGE = 3.0F;
  static final float TWO_HANDED_DAMAGE = 4.0F;

  private BashRule() {}

  public static float damage(final boolean twoHanded) {
    return twoHanded ? TWO_HANDED_DAMAGE : ONE_HANDED_DAMAGE;
  }

  public static boolean ready(final long now, final long lastBash) {
    return now - lastBash >= COOLDOWN_TICKS;
  }
}
