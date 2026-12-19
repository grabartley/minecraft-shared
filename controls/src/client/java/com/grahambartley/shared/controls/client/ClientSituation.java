package com.grahambartley.shared.controls.client;

import com.grahambartley.shared.controls.Situation;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;

record ClientSituation(@Nullable MinecraftClient client) implements Situation {

  static Situation now() {
    return new ClientSituation(MinecraftClient.getInstance());
  }

  @Override
  public boolean inWorld() {
    return client != null && client.player != null && client.currentScreen == null;
  }

  @Override
  public Optional<Class<?>> screen() {
    return client == null || client.currentScreen == null
        ? Optional.empty()
        : Optional.of(client.currentScreen.getClass());
  }

  @Override
  public boolean holding(final TagKey<Item> tag) {
    if (client == null || client.player == null) {
      return false;
    }
    for (final Hand hand : Hand.values()) {
      if (client.player.getStackInHand(hand).isIn(tag)) {
        return true;
      }
    }
    return false;
  }
}
