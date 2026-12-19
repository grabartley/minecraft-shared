package com.grahambartley.shared.controls.client.impl;

import com.grahambartley.shared.controls.Situation;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;

public record ClientSituation(@Nullable MinecraftClient client) implements Situation {

  public static Situation now() {
    return new ClientSituation(MinecraftClient.getInstance());
  }

  static boolean worldGetsKeys(@Nullable final Screen screen) {
    return screen == null || screen instanceof GameMenuScreen menu && !menu.shouldShowMenu();
  }

  @Override
  public boolean inWorld() {
    return client != null && client.player != null && worldGetsKeys(client.currentScreen);
  }

  @Override
  public Optional<Class<?>> screen() {
    return client == null || worldGetsKeys(client.currentScreen)
        ? Optional.empty()
        : Optional.of(client.currentScreen.getClass());
  }

  @Override
  public boolean holding(final TagKey<Item> tag) {
    return inEitherHand(stack -> stack.isIn(tag));
  }

  @Override
  public boolean holdingItem(final Class<? extends Item> type) {
    return inEitherHand(stack -> type.isInstance(stack.getItem()));
  }

  private boolean inEitherHand(final Predicate<ItemStack> test) {
    if (client == null || client.player == null) {
      return false;
    }
    for (final Hand hand : Hand.values()) {
      if (test.test(client.player.getStackInHand(hand))) {
        return true;
      }
    }
    return false;
  }
}
