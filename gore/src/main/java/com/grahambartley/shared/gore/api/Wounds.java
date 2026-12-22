package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.bleed.Bleeding;
import com.grahambartley.shared.gore.body.BodyAttachment;
import net.minecraft.entity.LivingEntity;

public final class Wounds {

  private Wounds() {}

  public static boolean bleeding(final LivingEntity entity) {
    return Bodies.state(entity).bleeding(entity.getWorld().getTime());
  }

  public static void gash(final LivingEntity entity, final int ticks) {
    if (entity.getWorld().isClient() || ticks <= 0 || !Bleeding.bleeds(entity)) {
      return;
    }
    entity.setAttached(
        BodyAttachment.TYPE, Bodies.state(entity).gash(entity.getWorld().getTime(), ticks));
  }

  public static void closeGash(final LivingEntity entity) {
    final BodyState body = entity.getAttached(BodyAttachment.TYPE);
    final long now = entity.getWorld().getTime();
    if (body == null || entity.getWorld().isClient() || !body.gashed(now)) {
      return;
    }
    entity.setAttached(BodyAttachment.TYPE, body.closeGash(now));
  }

  public static boolean close(final LivingEntity entity) {
    final BodyState body = Bodies.state(entity);
    final long now = entity.getWorld().getTime();
    if (entity.getWorld().isClient() || !body.bleeding(now)) {
      return false;
    }
    entity.setAttached(BodyAttachment.TYPE, body.closeWounds(now));
    return true;
  }
}
