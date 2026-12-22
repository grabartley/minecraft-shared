package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class TriggerPull {

  private TriggerPull() {}

  public static GunShooting.Outcome pull(
      final ServerWorld world,
      final PlayerEntity user,
      final Hand hand,
      final ItemStack stack,
      final ResolvedGun resolved) {
    final GunShooting.Outcome outcome = Shooting.fire(world, user, hand, stack, 0.0F, null);
    if (outcome == GunShooting.Outcome.FIRED) {
      Bursts.start(
          world,
          user,
          hand,
          stack,
          shots(resolved) - 1,
          resolved.stats().integer(GunStat.BURST_GAP));
    }
    cool(user, stack, resolved);
    return outcome;
  }

  public static void cool(
      final PlayerEntity user, final ItemStack stack, final ResolvedGun resolved) {
    final GunStats stats = resolved.stats();
    user.getItemCooldownManager()
        .set(
            stack.getItem(),
            (shots(resolved) - 1) * stats.integer(GunStat.BURST_GAP)
                + stats.integer(GunStat.FIRE_INTERVAL));
  }

  private static int shots(final ResolvedGun resolved) {
    return resolved.spec().action() == FireAction.BURST
        ? resolved.stats().integer(GunStat.BURST_SHOTS)
        : 1;
  }
}
