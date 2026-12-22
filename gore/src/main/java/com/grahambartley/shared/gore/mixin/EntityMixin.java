package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.CrawlPose;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin {

  @Inject(
      method = "startRiding(Lnet/minecraft/entity/Entity;Z)Z",
      at = @At("HEAD"),
      cancellable = true)
  private void gbGore$noMountWithoutLegs(
      final Entity vehicle, final boolean force, final CallbackInfoReturnable<Boolean> cir) {
    if ((Object) this instanceof LivingEntity rider && !CrawlPose.mayRide(rider, vehicle)) {
      cir.setReturnValue(false);
    }
  }
}
