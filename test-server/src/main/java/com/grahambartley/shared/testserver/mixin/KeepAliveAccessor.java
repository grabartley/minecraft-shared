package com.grahambartley.shared.testserver.mixin;

import net.minecraft.server.network.ServerCommonNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerCommonNetworkHandler.class)
public interface KeepAliveAccessor {

  @Accessor("waitingForKeepAlive")
  boolean gbTestServer$isWaiting();

  @Accessor("waitingForKeepAlive")
  void gbTestServer$setWaiting(boolean waiting);

  @Accessor("keepAliveId")
  void gbTestServer$setId(long id);
}
