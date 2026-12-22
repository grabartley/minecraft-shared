package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.api.Hands;
import com.grahambartley.shared.gore.body.BodyAttachment;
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

  @Unique private boolean gbGore$aiming;

  @Unique private boolean gbGore$hadBody;

  @WrapOperation(
      method = "updateAttackType",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
  private boolean gbGore$takeUpTheBowOnlyWithBothArms(
      final ItemStack held, final Item bow, final Operation<Boolean> isOf) {
    gbGore$aiming = HandLimits.aims(self(), isOf.call(held, bow), bow);
    return gbGore$aiming;
  }

  @Inject(method = "tickMovement", at = @At("HEAD"))
  private void gbGore$changeStanceWhenTheBodyChanges(final CallbackInfo ci) {
    final AbstractSkeletonEntity self = self();
    final boolean hadBody = gbGore$hadBody;
    gbGore$hadBody = self.hasAttached(BodyAttachment.TYPE);
    if (!gbGore$hadBody && !hadBody) {
      return;
    }
    if (!self.getWorld().isClient()
        && HandRules.changesStance(
            gbGore$aiming, HandLimits.aims(self, self.isHolding(Items.BOW), Items.BOW))) {
      self.updateAttackType();
    }
  }

  @Inject(method = "shootAt", at = @At("HEAD"), cancellable = true)
  private void gbGore$shootOnlyWithBothArms(
      final LivingEntity target, final float pull, final CallbackInfo ci) {
    if (!Hands.wields(self(), Items.BOW)) {
      ci.cancel();
    }
  }

  @ModifyReturnValue(method = "canUseRangedWeapon", at = @At("RETURN"))
  private boolean gbGore$aimOnlyWithBothArms(
      final boolean usable, @Local(argsOnly = true) final RangedWeaponItem weapon) {
    return HandLimits.aims(self(), usable, weapon);
  }

  @Unique
  private AbstractSkeletonEntity self() {
    return (AbstractSkeletonEntity) (Object) this;
  }
}
