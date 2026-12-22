package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyRule;
import com.grahambartley.shared.gore.api.Hands;
import com.grahambartley.shared.gore.limb.HandRules;
import com.grahambartley.shared.gore.limb.LimbModifiers;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
abstract class MobEntityMixin {

  @ModifyReturnValue(method = "getMainArm", at = @At("RETURN"))
  private Arm gbGore$fightWithTheArmLeft(final Arm natural) {
    return Hands.mainArm(natural, Bodies.state((MobEntity) (Object) this));
  }

  @ModifyReturnValue(method = "getAttackBox", at = @At("RETURN"))
  private Box gbGore$strikeCloserFromTheGround(final Box attack) {
    return LimbModifiers.attackBox((MobEntity) (Object) this, attack);
  }

  @Inject(method = "tryAttack", at = @At("HEAD"), cancellable = true)
  private void gbGore$noBlowsWithoutArms(
      final Entity target, final CallbackInfoReturnable<Boolean> cir) {
    final MobEntity self = (MobEntity) (Object) this;
    if (!HandRules.strikes(Bodies.state(self), BodyRule.of(self).bitesWithoutArms())) {
      cir.setReturnValue(false);
    }
  }
}
