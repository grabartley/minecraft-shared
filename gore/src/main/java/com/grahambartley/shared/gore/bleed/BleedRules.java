package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.settings.GoreSettings;
import net.fabricmc.fabric.api.util.TriState;

public final class BleedRules {

  static final int TICKS_PER_SECOND = 20;
  static final float HEALTH_PER_PULSE = 1.0F;
  static final float HEALTH_FLOOR = 2.0F;
  static final float SEAR_DAMAGE = 2.0F;
  static final float SEAR_FLOOR = 1.0F;

  private BleedRules() {}

  public static int bleedTicks(final GoreSettings settings) {
    return settings.bleedSeconds() * TICKS_PER_SECOND;
  }

  public static boolean bleeds(final TriState hooked, final boolean bloodless) {
    return hooked.orElse(!bloodless);
  }

  public static boolean pulses(final long cutAt, final long now, final int pulseSeconds) {
    final long since = now - cutAt;
    return since > 0 && since % ((long) pulseSeconds * TICKS_PER_SECOND) == 0;
  }

  public static float healthLoss(final float health) {
    return Math.max(0.0F, Math.min(HEALTH_PER_PULSE, health - HEALTH_FLOOR));
  }

  public static float searLoss(final float health) {
    return Math.max(0.0F, Math.min(SEAR_DAMAGE, health - SEAR_FLOOR));
  }
}
