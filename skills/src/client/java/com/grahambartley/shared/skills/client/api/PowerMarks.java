package com.grahambartley.shared.skills.client.api;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

@FunctionalInterface
public interface PowerMarks {

  PowerMark of(PlayerEntity player, Identifier skill);
}
