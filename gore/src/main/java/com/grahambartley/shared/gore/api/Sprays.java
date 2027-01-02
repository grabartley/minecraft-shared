package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.spray.SprayNetworking;
import com.grahambartley.shared.gore.spray.SprayPayload;
import com.grahambartley.shared.gore.spray.SprayRules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;

public final class Sprays {

  private Sprays() {}

  public static void spray(
      final LivingEntity entity, final Spray spray, final float yaw, final float entryShare) {
    SprayNetworking.send(entity, new SprayPayload(entity.getId(), spray, yaw, entryShare, false));
  }

  public static float yaw(final LivingEntity entity, final DamageSource source) {
    final Entity from = source.getSource() != null ? source.getSource() : source.getAttacker();
    return from == null ? Float.NaN : yaw(entity, from);
  }

  public static float yaw(final Entity entity, final Entity from) {
    return SprayRules.sprayYaw(entity.getX() - from.getX(), entity.getZ() - from.getZ());
  }
}
