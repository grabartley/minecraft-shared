package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.limb.LimbModifiers;
import net.minecraft.entity.LivingEntity;

public final class LimbPenalties {

  private LimbPenalties() {}

  public static boolean aloft(final LivingEntity entity) {
    return entity.isFallFlying() || GoreEvents.ALOFT.invoker().test(entity);
  }

  public static int meleeCooldown(final LivingEntity entity, final int baseTicks) {
    return entity.hasAttached(BodyAttachment.TYPE)
        ? LimbModifiers.cost(entity).cooldown(baseTicks)
        : baseTicks;
  }
}
