package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.effect.Creatures;
import com.grahambartley.shared.guns.effect.HeldEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;

public final class OutlineOptic {

  private static double range;

  private OutlineOptic() {}

  static double range(final GunEffects effects, final double aimShare) {
    return aimShare < 1.0 ? 0.0 : effects.outline().map(GunEffects.Outline::range).orElse(0.0);
  }

  static void tick(final MinecraftClient client) {
    range =
        client.player == null
            ? 0.0
            : range(HeldEffects.of(client.player, Hand.MAIN_HAND), ClientAim.share());
  }

  public static boolean shows(final ClientPlayerEntity player, final Entity entity) {
    return range > 0.0
        && player != null
        && Creatures.counts(entity, player)
        && !entity.isInvisibleTo(player)
        && entity.squaredDistanceTo(player) <= range * range;
  }
}
