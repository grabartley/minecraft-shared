package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.util.Identifier;

public final class Subduing {

  static final float HEALTH_LEFT = 1.0F;

  private static final Identifier FIRST = Guns.id("subduing");

  private Subduing() {}

  public static void register() {
    ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
    ServerLivingEntityEvents.ALLOW_DEATH.register(FIRST, Subduing::allowDeath);
  }

  static boolean allowDeath(
      final LivingEntity target, final DamageSource source, final float amount) {
    if (source.getSource() instanceof BulletEntity bullet) {
      bullet.tookLastHealth();
    }
    if (!BulletEntity.nonLethal(source)) {
      return true;
    }
    target.setHealth(HEALTH_LEFT);
    GunEvents.SUBDUED.invoker().subdued(target, source);
    return false;
  }
}
