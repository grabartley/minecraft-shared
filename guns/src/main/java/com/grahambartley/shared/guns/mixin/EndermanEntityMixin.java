package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.BulletEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndermanEntity.class)
abstract class EndermanEntityMixin {

  @WrapOperation(
      method = "damage",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/entity/damage/DamageSource;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
  private boolean grahambartleyGuns$bulletsLand(
      final DamageSource source, final TagKey<DamageType> tag, final Operation<Boolean> original) {
    return original.call(source, tag)
        && !(tag == DamageTypeTags.IS_PROJECTILE && BulletEntity.fired(source));
  }
}
