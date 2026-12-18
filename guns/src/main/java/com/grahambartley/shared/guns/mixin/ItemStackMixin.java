package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.reload.Cleaning;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {

  @Inject(method = "use", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGuns$clean(
      final World world,
      final PlayerEntity user,
      final Hand hand,
      final CallbackInfoReturnable<TypedActionResult<ItemStack>> info) {
    final ItemStack tool = (ItemStack) (Object) this;
    if (Cleaning.cleans(tool) && Cleaning.start(user, hand)) {
      info.setReturnValue(TypedActionResult.consume(tool));
    }
  }

  @Inject(method = "getMaxUseTime", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGuns$cleaningTime(
      final LivingEntity user, final CallbackInfoReturnable<Integer> info) {
    if (cleaning(user)) {
      info.setReturnValue(GunItem.USE_TICKS);
    }
  }

  @Inject(method = "usageTick", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGuns$cleaningTick(
      final World world, final LivingEntity user, final int remaining, final CallbackInfo info) {
    if (cleaning(user)) {
      Cleaning.tick(user, (ItemStack) (Object) this, GunItem.USE_TICKS - remaining);
      info.cancel();
    }
  }

  @Inject(method = "onStoppedUsing", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGuns$stopCleaning(
      final World world, final LivingEntity user, final int remaining, final CallbackInfo info) {
    if (cleaning(user)) {
      GunHolds.release(user);
      info.cancel();
    }
  }

  private boolean cleaning(final LivingEntity user) {
    final ItemStack tool = (ItemStack) (Object) this;
    return user != null
        && Cleaning.cleans(tool)
        && GunHolds.is(user, GunHolds.Hold.CLEAN)
        && user.getActiveItem() == tool;
  }
}
