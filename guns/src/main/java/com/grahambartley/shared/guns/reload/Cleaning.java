package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunTags;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class Cleaning {

  private Cleaning() {}

  public static boolean cleans(final ItemStack tool) {
    return tool.isIn(GunTags.GUN_CLEANING_TOOLS);
  }

  public static Optional<Hand> gunHand(final LivingEntity holder, final Hand toolHand) {
    final Hand other = ResolvedGun.other(toolHand);
    final ItemStack gun = holder.getStackInHand(other);
    return gun.getItem() instanceof GunItem
            && GunComponents.state(gun).wear() > 0
            && GunEvents.MAY_HANDLE.invoker().mayHandle(holder, gun, GunEvents.Handling.CLEAN)
        ? Optional.of(other)
        : Optional.empty();
  }

  public static boolean start(final LivingEntity holder, final Hand toolHand) {
    final Optional<Hand> gunHand = gunHand(holder, toolHand);
    if (gunHand.isEmpty()) {
      return false;
    }
    GunHolds.hold(holder, GunHolds.Hold.CLEAN);
    holder.setCurrentHand(toolHand);
    if (!holder.getWorld().isClient()) {
      ResolvedGun.of(holder, gunHand.get(), holder.getStackInHand(gunHand.get()))
          .ifPresent(
              gun -> {
                GunNoise.play(holder, gun.spec().sounds().clean());
                GunActions.play(
                    holder,
                    gunHand.get(),
                    gun.spec(),
                    GunClip.CLEAN,
                    gun.stats().integer(GunStat.CLEANING_TICKS));
              });
      GunEvents.CUE.invoker().cued(holder, gunHand.get(), GunEvents.CLEAN);
    }
    return true;
  }

  public static void stopped(final LivingEntity holder) {
    GunActions.end(holder, GunClip.CLEAN);
    GunHolds.release(holder);
  }

  public static void watch(final LivingEntity holder) {
    if (GunHolds.is(holder, GunHolds.Hold.CLEAN) && !cleans(holder.getActiveItem())) {
      stopped(holder);
    }
  }

  public static void tick(final LivingEntity holder, final ItemStack tool, final int used) {
    if (holder.getWorld().isClient()) {
      return;
    }
    final Hand toolHand = holder.getActiveHand();
    final Optional<Hand> gunHand = gunHand(holder, toolHand);
    if (gunHand.isEmpty()) {
      holder.stopUsingItem();
      return;
    }
    final ItemStack gun = holder.getStackInHand(gunHand.get());
    final int needed =
        ResolvedGun.of(holder, gunHand.get(), gun)
            .map(resolved -> resolved.stats().integer(GunStat.CLEANING_TICKS))
            .orElse((int) GunStat.CLEANING_TICKS.defaultValue());
    if (used < needed) {
      return;
    }
    GunComponents.set(gun, GunComponents.state(gun).withWear(0));
    if (tool.isDamageable()) {
      tool.damage(1, holder, LivingEntity.getSlotForHand(toolHand));
    }
    holder.stopUsingItem();
  }
}
