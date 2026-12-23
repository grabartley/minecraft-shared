package com.grahambartley.shared.skills.api;

import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface PowerCheck {

  Optional<PowerRefusal> check(ServerPlayerEntity player, PowerUse use);
}
