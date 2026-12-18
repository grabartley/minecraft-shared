package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.limb.Crawling;
import com.grahambartley.shared.gore.limb.HandRules;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
abstract class PlayerEntityMixin {

  @Inject(method = "updatePose", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$crawlWithNoLegs(final CallbackInfo ci) {
    final PlayerEntity self = (PlayerEntity) (Object) this;
    if (Crawling.holdsLow(self)) {
      self.setPose(EntityPose.SWIMMING);
      ci.cancel();
    }
  }

  @ModifyReturnValue(method = "getMainArm", at = @At("RETURN"))
  private Arm grahambartleyGore$fightWithTheArmLeft(final Arm natural) {
    return HandRules.mainArm(natural, Bodies.state((PlayerEntity) (Object) this));
  }
}
