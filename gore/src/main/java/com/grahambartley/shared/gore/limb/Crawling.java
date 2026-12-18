package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.Bodies;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Crawling {

  private static final double FIT_MARGIN = 1.0E-7;

  private Crawling() {}

  public static boolean crawls(final LivingEntity entity) {
    return entity.hasAttached(Bodies.TYPE)
        && CrawlRules.crawls(Bodies.state(entity), LimbPenalties.aloft(entity));
  }

  public static boolean holdsLow(final LivingEntity entity) {
    return CrawlRules.holdsLow(
        crawls(entity), entity.isAlive(), entity.isSleeping(), entity.hasVehicle());
  }

  public static void tick(final LivingEntity entity) {
    if (entity instanceof PlayerEntity) {
      return;
    }
    final boolean low = holdsLow(entity);
    final EntityPose current = entity.getPose();
    if (!CrawlRules.settles(low, current)) {
      return;
    }
    final EntityPose next = CrawlRules.pose(low, current, !low && roomToStand(entity));
    if (next != current) {
      entity.setPose(next);
    }
  }

  public static EntityDimensions dimensions(
      final LivingEntity entity, final EntityPose pose, final EntityDimensions dimensions) {
    return CrawlRules.lowShape(pose, entity instanceof PlayerEntity)
        ? CrawlRules.low(dimensions, entity.getScaleFactor() * entity.getScale())
        : dimensions;
  }

  public static boolean diesLow(final LivingEntity entity) {
    return CrawlRules.diesLow(crawls(entity), entity.hasVehicle());
  }

  public static boolean mayRide(final LivingEntity rider, final Entity vehicle) {
    return CrawlRules.mayRide(crawls(rider), vehicle instanceof LivingEntity);
  }

  private static boolean roomToStand(final LivingEntity entity) {
    return entity
        .getWorld()
        .isSpaceEmpty(
            entity,
            entity
                .getDimensions(EntityPose.STANDING)
                .getBoxAt(entity.getPos())
                .contract(FIT_MARGIN));
  }
}
