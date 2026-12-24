package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.OwnSmoke;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParticleManager.class)
abstract class ParticleManagerMixin {

  @ModifyReturnValue(
      method =
          "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
      at = @At("RETURN"))
  private Particle gbGuns$markOwnSmoke(final Particle particle) {
    OwnSmoke.mark(particle);
    return particle;
  }
}
