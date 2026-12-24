package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.GunComponents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class HeldEffects {

  static final int EVENT_TICKS = 5;

  private HeldEffects() {}

  static boolean reports(final LivingEntity holder) {
    return holder.age % EVENT_TICKS == 0;
  }

  public static GunEffects of(final LivingEntity holder, final Hand hand) {
    final ItemStack gun = holder.getStackInHand(hand);
    if (!(gun.getItem() instanceof GunItem item)) {
      return GunEffects.NONE;
    }
    final GunData data = GunDefinitions.of(holder.getWorld());
    return data.gun(item.gun())
        .map(spec -> ResolvedGun.effects(data, spec, GunComponents.state(gun)))
        .orElse(GunEffects.NONE);
  }

  public static void tick(final LivingEntity holder) {
    if (!holder.isAlive() || holder.isSpectator()) {
      return;
    }
    for (final Hand hand : Hand.values()) {
      final GunEffects effects = of(holder, hand);
      effects.laser().ifPresent(laser -> LaserBeams.tick(holder, hand, laser));
      effects
          .light()
          .filter(light -> LightSwitch.on(holder.getStackInHand(hand)))
          .ifPresent(light -> GunLights.shine(holder, hand, light));
    }
  }
}
