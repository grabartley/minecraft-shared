package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.fire.Casings;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class HandLoading {

  private HandLoading() {}

  public static boolean fill(
      final PlayerEntity player, final ItemStack gun, final ItemStack rounds) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(player, gun, false);
    if (resolved.isEmpty()) {
      return false;
    }
    final GunSpec spec = resolved.get().spec();
    final GunState state = GunComponents.state(gun);
    if (!loads(spec, rounds)) {
      return false;
    }
    final int used = taken(spec, resolved.get().stats(), state, rounds);
    if (used == 0 || !Reloader.mayReload(player, gun)) {
      GunNoise.byHand(player, spec.sounds().click());
      return true;
    }
    GunComponents.set(
        gun,
        loaded(Casings.emptied(player, Hand.MAIN_HAND, spec, state), rounds.copyWithCount(used)));
    rounds.decrementUnlessCreative(used, player);
    spec.steps().stream()
        .filter(step -> isLoading(step.action()))
        .findFirst()
        .ifPresent(step -> GunNoise.byHand(player, step.sound(false)));
    return true;
  }

  static int taken(
      final GunSpec spec, final GunStats stats, final GunState state, final ItemStack rounds) {
    if (!loads(spec, rounds)) {
      return 0;
    }
    return Math.min(rounds.getCount(), ReloadPlan.room(stats, state) + (state.chambered() ? 0 : 1));
  }

  private static boolean loads(final GunSpec spec, final ItemStack rounds) {
    return spec.cycles() && spec.ammo().matches(rounds);
  }

  static GunState loaded(final GunState state, final ItemStack rounds) {
    final GunState rested = state.withProgress(0);
    if (rested.chambered()) {
      return rested.withFeed(Stacks.pushed(rested.feed(), rounds));
    }
    final GunState chambered = rested.withChamber(rounds);
    return rounds.getCount() == 1
        ? chambered
        : chambered.withFeed(
            Stacks.pushed(rested.feed(), rounds.copyWithCount(rounds.getCount() - 1)));
  }

  private static boolean isLoading(final StepAction action) {
    return action == StepAction.SWAP_MAGAZINE || action == StepAction.INSERT_ROUND;
  }
}
