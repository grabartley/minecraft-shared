package com.grahambartley.shared.gore.client.body;

import net.minecraft.entity.EntityPose;

public final class CrawlTilt {

  private static final float LOW_Y = -1.0F;
  private static final float LOW_Z = 0.3F;

  private static final float FLAT = -90.0F;

  private CrawlTilt() {}

  public static boolean tilts(
      final boolean player, final boolean legless, final EntityPose pose, final boolean swimming) {
    return !player && legless && pose == EntityPose.SWIMMING && !swimming;
  }

  public static float degrees(final boolean inWater, final float pitch) {
    return inWater ? FLAT - pitch : FLAT;
  }

  public static float lowY(final float size) {
    return LOW_Y * size;
  }

  public static float lowZ(final float size) {
    return LOW_Z * size;
  }
}
