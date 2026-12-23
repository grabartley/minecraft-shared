package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.bleed.Bleeding;
import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.limb.CrawlPose;
import com.grahambartley.shared.gore.limb.LimbModifiers;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

  @Inject(method = "tick", at = @At("TAIL"))
  private void gbGore$tickBody(final CallbackInfo ci) {
    final LivingEntity self = (LivingEntity) (Object) this;
    if (self.getWorld().isClient()) {
      if (self instanceof PlayerEntity player && player.isMainPlayer()) {
        LimbModifiers.stopBarredSprint(player);
      }
      return;
    }
    Bleeding.tick(self);
    BodyAttachment.tick(self);
    CrawlPose.tick(self);
  }

  @ModifyVariable(method = "setSprinting", at = @At("HEAD"), argsOnly = true)
  private boolean gbGore$noSprintOnOneLeg(final boolean sprinting) {
    return sprinting && !LimbModifiers.sprintBarred((LivingEntity) (Object) this);
  }

  @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
  private void gbGore$crawlLowWithNoLegs(
      final EntityPose pose, final CallbackInfoReturnable<EntityDimensions> cir) {
    cir.setReturnValue(
        CrawlPose.dimensions((LivingEntity) (Object) this, pose, cir.getReturnValue()));
  }
}
