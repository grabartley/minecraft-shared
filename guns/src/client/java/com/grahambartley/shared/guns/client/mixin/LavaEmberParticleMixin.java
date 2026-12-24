package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.OwnSmoke;
import com.grahambartley.shared.guns.client.OwnSmokeParticle;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.particle.LavaEmberParticle;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LavaEmberParticle.class)
abstract class LavaEmberParticleMixin {

  @WrapMethod(method = "tick")
  private void gbGuns$trailOwnSmoke(final Operation<Void> original) {
    if (((OwnSmokeParticle) this).gbGuns$leftOwnGun()) {
      OwnSmoke.during(original::call);
    } else {
      original.call();
    }
  }
}
