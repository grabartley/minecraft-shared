package com.grahambartley.shared.controls.client.impl;

import com.grahambartley.shared.controls.Situation;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.TagKey;
import org.jetbrains.annotations.Nullable;

public record ClientSituation(boolean playing, @Nullable Screen current, List<ItemStack> hands)
    implements Situation {

  public ClientSituation {
    hands = List.copyOf(hands);
  }

  public static Situation now() {
    return of(MinecraftClient.getInstance());
  }

  static ClientSituation of(@Nullable final MinecraftClient client) {
    if (client == null) {
      return new ClientSituation(false, null, List.of());
    }
    if (client.player == null) {
      return new ClientSituation(false, client.currentScreen, List.of());
    }
    return new ClientSituation(
        true,
        client.currentScreen,
        List.of(client.player.getMainHandStack(), client.player.getOffHandStack()));
  }

  @Override
  public boolean inWorld() {
    return playing && worldGetsKeys();
  }

  @Override
  public Optional<Class<?>> screen() {
    return worldGetsKeys() ? Optional.empty() : Optional.of(current.getClass());
  }

  @Override
  public boolean holdingTag(final TagKey<Item> tag) {
    return inEitherHand(stack -> stack.isIn(tag));
  }

  @Override
  public boolean holdingItem(final Class<? extends Item> type) {
    return inEitherHand(stack -> type.isInstance(stack.getItem()));
  }

  @Override
  public boolean holdingInMainHand(final Class<? extends Item> type) {
    return !hands.isEmpty() && type.isInstance(hands.getFirst().getItem());
  }

  private boolean worldGetsKeys() {
    return current == null || current instanceof GameMenuScreen menu && !menu.shouldShowMenu();
  }

  private boolean inEitherHand(final Predicate<ItemStack> test) {
    return hands.stream().anyMatch(test);
  }
}
