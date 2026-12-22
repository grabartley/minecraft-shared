package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.UnseenBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.block.BlockState;
import net.minecraft.world.dimension.NetherPortal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetherPortal.class)
public abstract class NetherPortalMixin {

  @ModifyReturnValue(method = "validStateInsidePortal", at = @At("RETURN"))
  private static boolean gbGuns$openInGunLight(final boolean valid, final BlockState state) {
    return valid || UnseenBlock.open(state);
  }
}
