package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.level.AwarenessLevel;
import net.minecraft.SharedConstants;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class NoticeRate {

  public static final double QUICKEST_SECONDS = 0.5;
  public static final double SLOWEST_SECONDS = 3.0;
  public static final double CLOSE_SHARE = 0.25;
  public static final double OFF_CENTRE_DEGREES = 30.0;
  public static final int DARK_LIGHT = 4;

  private NoticeRate() {}

  public static double reactionSeconds(final double distance, final double range) {
    final double close = range * CLOSE_SHARE;
    if (distance <= close || range <= close) {
      return QUICKEST_SECONDS;
    }
    final double share = Math.min(1.0, (distance - close) / (range - close));
    return QUICKEST_SECONDS + share * (SLOWEST_SECONDS - QUICKEST_SECONDS);
  }

  public static double perSecond(
      final double distance, final double range, final double offCentre, final int light) {
    double rate = AwarenessLevel.MAX / reactionSeconds(distance, range);
    if (Math.abs(offCentre) > OFF_CENTRE_DEGREES) {
      rate /= 2.0;
    }
    if (light <= DARK_LIGHT) {
      rate /= 2.0;
    }
    return rate;
  }

  public static double perSecond(final Sighting sighting, final double range, final int light) {
    return perSecond(sighting.distance(), range, sighting.offCentre(), light);
  }

  public static double over(final double perSecond, final int ticks) {
    return perSecond * ticks / SharedConstants.TICKS_PER_SECOND;
  }

  public static int lightAt(final World world, final Vec3d playerEye) {
    return world.getLightLevel(BlockPos.ofFloored(playerEye));
  }
}
