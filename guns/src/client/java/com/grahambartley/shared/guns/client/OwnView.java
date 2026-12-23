package com.grahambartley.shared.guns.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

final class OwnView {

  private OwnView() {}

  static boolean of(final LivingEntity holder) {
    final MinecraftClient client = MinecraftClient.getInstance();
    return client.getCameraEntity() == holder && client.options.getPerspective().isFirstPerson();
  }
}
