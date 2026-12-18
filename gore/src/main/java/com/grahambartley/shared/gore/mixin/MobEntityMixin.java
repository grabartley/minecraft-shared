package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.limb.HandRules;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import com.grahambartley.shared.gore.sever.BodyRuleData;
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
  private Arm grahambartleyGore$fightWithTheArmLeft(final Arm natural) {
    return HandRules.mainArm(natural, Bodies.state((MobEntity) (Object) this));
  }

  @ModifyReturnValue(method = "getAttackBox", at = @At("RETURN"))
  private Box grahambartleyGore$strikeCloserFromTheGround(final Box attack) {
    return LimbPenalties.attackBox((MobEntity) (Object) this, attack);
  }

  @Inject(method = "tryAttack", at = @At("HEAD"), cancellable = true)
  private void grahambartleyGore$noBlowsWithoutArms(
      final Entity target, final CallbackInfoReturnable<Boolean> cir) {
    final MobEntity self = (MobEntity) (Object) this;
    if (!HandRules.strikes(Bodies.state(self), BodyRuleData.rule(self).bitesWithoutArms())) {
      cir.setReturnValue(false);
    }
  }
}
