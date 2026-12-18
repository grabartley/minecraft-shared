package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.limb.HandLimits;
import com.grahambartley.shared.gore.limb.HandRules;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSkeletonEntity.class)
abstract class AbstractSkeletonEntityMixin {

  @Unique private boolean grahambartleyGore$aiming;

  @Unique private boolean grahambartleyGore$hadBody;

  @WrapOperation(
      method = "updateAttackType",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
  private boolean grahambartleyGore$takeUpTheBowOnlyWithBothArms(
      final ItemStack held, final Item bow, final Operation<Boolean> isOf) {
    grahambartleyGore$aiming = HandLimits.aims(self(), isOf.call(held, bow), bow);
    return grahambartleyGore$aiming;
  }

  @Inject(method = "tickMovement", at = @At("HEAD"))
  private void grahambartleyGore$changeStanceWhenTheBodyChanges(final CallbackInfo ci) {
    final AbstractSkeletonEntity self = self();
    final boolean hadBody = grahambartleyGore$hadBody;
    grahambartleyGore$hadBody = self.hasAttached(Bodies.TYPE);
    if (!grahambartleyGore$hadBody && !hadBody) {
      return;
    }
    if (!self.getWorld().isClient()
        && HandRules.changesStance(
            grahambartleyGore$aiming,
            HandLimits.aims(self, self.isHolding(Items.BOW), Items.BOW))) {
      self.updateAttackType();
    }
  }

  @Inject(method = "shootAt", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$shootOnlyWithBothArms(
      final LivingEntity target, final float pull, final CallbackInfo ci) {
    if (!HandLimits.wields(self(), Items.BOW)) {
      ci.cancel();
    }
  }

  @ModifyReturnValue(method = "canUseRangedWeapon", at = @At("RETURN"))
  private boolean grahambartleyGore$aimOnlyWithBothArms(
      final boolean usable, @Local(argsOnly = true) final RangedWeaponItem weapon) {
    return HandLimits.aims(self(), usable, weapon);
  }

  @Unique
  private AbstractSkeletonEntity self() {
    return (AbstractSkeletonEntity) (Object) this;
  }
}
