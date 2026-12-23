package com.grahambartley.shared.skills.api;

import net.minecraft.server.network.ServerPlayerEntity;

public interface PowerCost extends PowerCheck {

  void take(ServerPlayerEntity player, PowerUse use);
}
