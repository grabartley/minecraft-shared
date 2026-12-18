package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.limb.Crawling;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerEntityMixin {

  @ModifyReturnValue(method = "shouldSlowDown", at = @At("RETURN"))
  private boolean grahambartleyGore$crawlAtTheLimbCostPace(final boolean slow) {
    return slow && !Crawling.crawls((ClientPlayerEntity) (Object) this);
  }
}
