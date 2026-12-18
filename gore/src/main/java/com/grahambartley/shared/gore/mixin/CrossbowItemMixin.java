package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrossbowItem.class)
abstract class CrossbowItemMixin {

  @Inject(
      method =
          "shootAll(Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/item/ItemStack;FFLnet/minecraft/entity/LivingEntity;)V",
      at = @At("HEAD"),
      cancellable = true)
  private void grahambartleyGore$fireOnlyWithBothArms(
      final World world,
      final LivingEntity shooter,
      final Hand hand,
      final ItemStack crossbow,
      final float speed,
      final float divergence,
      final LivingEntity target,
      final CallbackInfo ci) {
    if (!HandLimits.wields(shooter, crossbow)) {
      ci.cancel();
    }
  }
}
