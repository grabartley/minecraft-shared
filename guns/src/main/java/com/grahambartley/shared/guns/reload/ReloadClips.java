package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.GunComponents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

final class ReloadClips {

  private ReloadClips() {}

  static void started(
      final LivingEntity holder,
      final Hand hand,
      final ItemStack gun,
      final ResolvedGun resolved,
      final ReloadStep first) {
    if (first.clip().isPresent()) {
      stepped(holder, hand, gun, resolved, first);
      return;
    }
    if (holder instanceof ServerPlayerEntity player) {
      final int stepTicks = Reloader.stepTicks(holder, gun, resolved.spec(), resolved.stats());
      GunActions.play(
          holder,
          hand,
          resolved.spec(),
          reload(gun),
          stepTicks * Reloader.stepsLeft(player, gun, resolved));
    }
  }

  static void stepped(
      final LivingEntity holder,
      final Hand hand,
      final ItemStack gun,
      final ResolvedGun resolved,
      final ReloadStep step) {
    if (step.clip().isPresent()) {
      GunActions.play(
          holder,
          hand,
          reload(gun),
          step.clip(),
          Reloader.stepTicks(holder, gun, resolved.spec(), resolved.stats()));
    }
  }

  private static GunClip reload(final ItemStack gun) {
    return GunComponents.state(gun).chambered() ? GunClip.PARTIAL_RELOAD : GunClip.EMPTY_RELOAD;
  }
}
