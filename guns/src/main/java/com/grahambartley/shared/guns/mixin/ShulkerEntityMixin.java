package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.BulletEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ShulkerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShulkerEntity.class)
abstract class ShulkerEntityMixin {

  @ModifyExpressionValue(
      method = "damage",
      at =
          @At(
              value = "CONSTANT",
              args = "classValue=net/minecraft/entity/projectile/PersistentProjectileEntity"))
  private boolean grahambartleyGuns$bulletsLand(
      final boolean projectile, @Local(argsOnly = true) final DamageSource source) {
    return projectile && !BulletEntity.fired(source);
  }
}
