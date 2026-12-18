package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.BulletEntity;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.boss.dragon.phase.AbstractSittingPhase;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSittingPhase.class)
abstract class AbstractSittingPhaseMixin {

  @Definition(id = "PersistentProjectileEntity", type = PersistentProjectileEntity.class)
  @Expression("? instanceof PersistentProjectileEntity")
  @ModifyExpressionValue(method = "modifyDamageTaken", at = @At("MIXINEXTRAS:EXPRESSION"))
  private boolean grahambartleyGuns$bulletsLand(
      final boolean projectile, @Local(argsOnly = true) final DamageSource source) {
    return projectile && !BulletEntity.fired(source);
  }
}
