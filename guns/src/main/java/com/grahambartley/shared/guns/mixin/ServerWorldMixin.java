package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.Shakes;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
abstract class ServerWorldMixin {

  @Inject(method = "createExplosion", at = @At("RETURN"))
  private void gbGuns$shakeNearbyPlayers(
      final CallbackInfoReturnable<Explosion> info,
      @Local(argsOnly = true) final World.ExplosionSourceType type) {
    if (type != World.ExplosionSourceType.TRIGGER) {
      final Explosion explosion = info.getReturnValue();
      Shakes.blast((ServerWorld) (Object) this, explosion.getPosition(), explosion.getPower());
    }
  }
}
