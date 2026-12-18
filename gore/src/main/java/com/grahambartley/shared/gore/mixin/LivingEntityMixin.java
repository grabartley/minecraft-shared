package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.limb.Crawling;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

  @Inject(method = "tick", at = @At("TAIL"))
  private void grahambartleyGore$tickBody(final CallbackInfo ci) {
    final LivingEntity self = (LivingEntity) (Object) this;
    if (self.getWorld().isClient()) {
      return;
    }
    Wounds.tick(self);
    Bodies.tick(self);
    Crawling.tick(self);
  }

  @ModifyVariable(method = "setSprinting", at = @At("HEAD"), argsOnly = true)
  private boolean grahambartleyGore$noSprintOnOneLeg(final boolean sprinting) {
    return sprinting && !LimbPenalties.sprintBarred((LivingEntity) (Object) this);
  }

  @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
  private void grahambartleyGore$crawlLowWithNoLegs(
      final EntityPose pose, final CallbackInfoReturnable<EntityDimensions> cir) {
    cir.setReturnValue(
        Crawling.dimensions((LivingEntity) (Object) this, pose, cir.getReturnValue()));
  }
}
