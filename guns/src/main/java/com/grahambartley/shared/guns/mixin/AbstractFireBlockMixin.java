package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.UnseenBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFireBlock.class)
public abstract class AbstractFireBlockMixin {

  @WrapOperation(
      method = "canPlaceAt",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isAir()Z"))
  private static boolean gbGuns$burnInGunLight(
      final BlockState state, final Operation<Boolean> isAir) {
    return isAir.call(state) || UnseenBlock.open(state);
  }
}
