package com.grahambartley.shared.skills.api;

import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface CooldownCut {

  List<Double> shares(ServerPlayerEntity player, PowerUse use);
}
