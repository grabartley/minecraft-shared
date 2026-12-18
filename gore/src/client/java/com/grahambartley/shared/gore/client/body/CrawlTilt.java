package com.grahambartley.shared.gore.client.body;

import net.minecraft.util.math.MathHelper;

public final class CrawlTilt {

  public static final float LOW_Y = -1.0F;
  public static final float LOW_Z = 0.3F;

  private static final float FLAT = -90.0F;

  private CrawlTilt() {}

  public static boolean tilts(final boolean player, final boolean tracked, final float leaning) {
    return !player && tracked && leaning > 0.0F;
  }

  public static float degrees(final float leaning, final boolean inWater, final float pitch) {
    return MathHelper.lerp(leaning, 0.0F, inWater ? FLAT - pitch : FLAT);
  }
}
