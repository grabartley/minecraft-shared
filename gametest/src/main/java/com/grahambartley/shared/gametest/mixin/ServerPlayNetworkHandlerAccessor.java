package com.grahambartley.shared.gametest.mixin;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayNetworkHandler.class)
public interface ServerPlayNetworkHandlerAccessor {

  @Accessor("requestedTeleportPos")
  Vec3d getPendingTeleportPos();

  @Accessor("requestedTeleportId")
  int getPendingTeleportId();

  @Accessor("sequence")
  int getSequenceToAcknowledge();
}
