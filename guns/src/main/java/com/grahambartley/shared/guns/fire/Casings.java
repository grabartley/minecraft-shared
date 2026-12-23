package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.network.CasingPayload;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.state.GunState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class Casings {

  static final double SEEN_FROM = 48.0;
  static final int MOST = 64;

  private Casings() {}

  static GunState spent(final GunSpec spec, final GunState state) {
    return spec.looks().casing().isPresent() && spec.keepsCasings()
        ? state.withSpent(state.spent() + 1)
        : state;
  }

  static int delay(final GunSpec spec, final GunStats stats) {
    return spec.racksByHand() ? stats.integer(GunStat.FIRE_INTERVAL) / 2 : 0;
  }

  static void shot(
      final LivingEntity shooter, final Hand hand, final GunSpec spec, final GunStats stats) {
    if (!spec.keepsCasings()) {
      throwOut(shooter, hand, spec, 1, delay(spec, stats), false);
    }
  }

  public static GunState emptied(
      final LivingEntity holder, final Hand hand, final GunSpec spec, final GunState state) {
    if (state.spent() == 0) {
      return state;
    }
    throwOut(holder, hand, spec, Math.min(MOST, state.spent()), 0, true);
    return state.withSpent(0);
  }

  private static void throwOut(
      final LivingEntity holder,
      final Hand hand,
      final GunSpec spec,
      final int count,
      final int delay,
      final boolean dropped) {
    if (!(holder.getWorld() instanceof ServerWorld world)) {
      return;
    }
    spec.looks()
        .casing()
        .flatMap(Registries.ITEM::getOrEmpty)
        .ifPresent(
            item ->
                GunNetworking.sendNear(
                    world,
                    holder.getPos(),
                    SEEN_FROM,
                    new CasingPayload(
                        holder.getId(),
                        hand == Hand.MAIN_HAND,
                        item,
                        spec.sounds().feel().casing(),
                        count,
                        delay,
                        dropped)));
  }
}
