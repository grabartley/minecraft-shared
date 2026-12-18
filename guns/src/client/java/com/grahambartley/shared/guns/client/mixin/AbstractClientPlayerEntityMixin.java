package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
abstract class AbstractClientPlayerEntityMixin {

  @Inject(method = "getFovMultiplier", at = @At("RETURN"), cancellable = true)
  private void grahambartleyGuns$aim(final CallbackInfoReturnable<Float> info) {
    final AbstractClientPlayerEntity player = (AbstractClientPlayerEntity) (Object) this;
    if (!player.isSneaking()) {
      return;
    }
    for (final Hand hand : Hand.values()) {
      final var gun = ResolvedGun.of(player, hand, player.getStackInHand(hand));
      if (gun.isPresent() && gun.get().spec().aims()) {
        info.setReturnValue(info.getReturnValueF() / (float) gun.get().stats().get(GunStat.ZOOM));
        return;
      }
    }
  }
}
