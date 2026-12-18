package com.grahambartley.shared.gore.mixin;

import com.grahambartley.shared.gore.limb.HandLimits;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerPlayNetworkHandlerMixin {

  @Shadow public ServerPlayerEntity player;

  @Inject(
      method = "onPlayerAction",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/server/world/ServerWorld;)V",
              shift = At.Shift.AFTER),
      cancellable = true)
  private void grahambartleyGore$noSwapWithoutTwoHands(
      final PlayerActionC2SPacket packet, final CallbackInfo ci) {
    if (packet.getAction() == PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND
        && !HandLimits.bothArms(player)) {
      ci.cancel();
    }
  }
}
