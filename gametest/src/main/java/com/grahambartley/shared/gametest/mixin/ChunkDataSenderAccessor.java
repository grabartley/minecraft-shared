package com.grahambartley.shared.gametest.mixin;

import net.minecraft.server.network.ChunkDataSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkDataSender.class)
public interface ChunkDataSenderAccessor {

  @Accessor("unacknowledgedBatches")
  int getUnacknowledgedBatches();
}
