package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.rule.AimProgress;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class HeldGuns {

  private HeldGuns() {}

  public static boolean inMainHand(final LivingEntity holder) {
    return holder.getMainHandStack().getItem() instanceof GunItem;
  }

  public static Optional<ResolvedGun> main(final LivingEntity holder) {
    return ResolvedGun.of(holder, Hand.MAIN_HAND, holder.getMainHandStack());
  }

  public static Optional<ResolvedGun> off(final LivingEntity holder) {
    return ResolvedGun.of(holder, Hand.OFF_HAND, holder.getOffHandStack());
  }

  public static boolean dual(final LivingEntity holder) {
    final Optional<ResolvedGun> main = main(holder);
    final Optional<ResolvedGun> off = off(holder);
    return main.isPresent()
        && off.isPresent()
        && GunControls.dual(true, main.get().spec().twoHanded(), off.get().spec().twoHanded());
  }

  public static GunControls.MainUse mainUse(final LivingEntity holder) {
    final Optional<ResolvedGun> main = main(holder);
    if (main.isEmpty()) {
      return GunControls.MainUse.HANDLE;
    }
    final ItemStack stack = holder.getMainHandStack();
    final GunState state = GunComponents.state(stack);
    return GunControls.mainUse(
        dual(holder),
        main.get().blocked(),
        GunControls.holdClears(main.get().spec().controls(), state.jammed())
            && mayClear(holder, stack),
        ReloadPlan.fireable(main.get().spec(), state),
        Reloader.canStart(holder, Hand.MAIN_HAND, stack));
  }

  static boolean mayClear(final LivingEntity holder, final ItemStack gun) {
    return GunEvents.MAY_HANDLE.invoker().mayHandle(holder, gun, GunEvents.Handling.CLEAR);
  }

  public static boolean useReaches(final LivingEntity holder, final Hand hand) {
    return GunControls.useReaches(inMainHand(holder), dual(holder), hand == Hand.OFF_HAND);
  }

  public static boolean aimable(final LivingEntity holder) {
    final Optional<ResolvedGun> main = main(holder);
    return GunControls.aimable(
        main.isPresent(),
        dual(holder),
        main.map(ResolvedGun::blocked).orElse(false),
        holder.isUsingItem());
  }

  public static int aimTicks(final ResolvedGun gun) {
    return AimProgress.ticks(gun.stats().integer(GunStat.AIM_TICKS), gun.stats().get(GunStat.ZOOM));
  }
}
