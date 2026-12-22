package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;

public final class Reloading {

  private Reloading() {}

  public static boolean reloading(final LivingEntity holder) {
    return KeyedReloads.reloading(holder)
        || holder.isUsingItem()
            && holder.getActiveItem().getItem() instanceof GunItem
            && GunHolds.is(holder, GunHolds.Hold.RELOAD);
  }

  public static boolean start(final LivingEntity holder, final Hand hand) {
    if (holder.isUsingItem()
        || reloading(holder)
        || !Reloader.canStart(holder, hand, holder.getStackInHand(hand))) {
      return false;
    }
    GunHolds.hold(holder, GunHolds.Hold.RELOAD);
    holder.setCurrentHand(hand);
    return true;
  }

  public static void stopReloading(final LivingEntity holder) {
    KeyedReloads.stop(holder);
    if (reloading(holder)) {
      holder.stopUsingItem();
    }
  }

  public static void attacking(final LivingEntity holder, final Hand attackingHand) {
    KeyedReloads.attacking(holder, attackingHand);
    if (ReloadPlan.pausedBy(
        holder.isUsingItem() && GunHolds.is(holder, GunHolds.Hold.RELOAD),
        holder.getActiveHand() != attackingHand)) {
      holder.stopUsingItem();
    }
  }
}
