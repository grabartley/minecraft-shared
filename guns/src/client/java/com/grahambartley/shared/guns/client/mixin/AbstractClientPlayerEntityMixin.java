package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.ClientAim;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.AimProgress;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
abstract class AbstractClientPlayerEntityMixin {

  @Inject(method = "getFovMultiplier", at = @At("RETURN"), cancellable = true)
  private void gbGuns$aim(final CallbackInfoReturnable<Float> info) {
    final AbstractClientPlayerEntity player = (AbstractClientPlayerEntity) (Object) this;
    final double share = ClientAim.share();
    if (share <= 0.0 || player != MinecraftClient.getInstance().player) {
      return;
    }
    HeldGuns.main(player)
        .ifPresent(
            gun ->
                info.setReturnValue(
                    info.getReturnValueF()
                        / (float) AimProgress.zoom(gun.stats().get(GunStat.ZOOM), share)));
  }
}
