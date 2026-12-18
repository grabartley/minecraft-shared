package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;

public final class CrawlRules {

  public static final float HEIGHT = 0.6F;

  static final float EYE_HEIGHT = 0.4F;

  private CrawlRules() {}

  public static boolean legless(final BodyState body) {
    return body.missing(BodyPart.RIGHT_LEG) && body.missing(BodyPart.LEFT_LEG);
  }

  public static boolean crawls(final BodyState body, final boolean aloft) {
    return !aloft && legless(body);
  }

  public static boolean holdsLow(
      final boolean crawls, final boolean alive, final boolean sleeping, final boolean riding) {
    return crawls && alive && !sleeping && !riding;
  }

  public static boolean settles(final boolean holdsLow, final EntityPose current) {
    return holdsLow || current == EntityPose.SWIMMING;
  }

  public static boolean lowShape(final EntityPose pose, final boolean player) {
    return pose == EntityPose.SWIMMING && !player;
  }

  public static EntityPose pose(
      final boolean holdsLow, final EntityPose current, final boolean roomToStand) {
    if (holdsLow) {
      return EntityPose.SWIMMING;
    }
    return current == EntityPose.SWIMMING && roomToStand ? EntityPose.STANDING : current;
  }

  public static EntityDimensions low(final EntityDimensions standing, final float scale) {
    final float height = Math.min(standing.height(), HEIGHT * scale);
    return EntityDimensions.changing(standing.width(), height)
        .withEyeHeight(height * EYE_HEIGHT / HEIGHT);
  }

  public static boolean diesLow(final boolean crawls, final boolean riding) {
    return crawls && !riding;
  }

  public static boolean mayRide(final boolean crawls, final boolean livingMount) {
    return !crawls || !livingMount;
  }
}
