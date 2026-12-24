package com.grahambartley.shared.menus.client.recipe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ClickableWidget;

final class KeyboardFocus {

  private KeyboardFocus() {}

  static boolean isOn(final ClickableWidget widget) {
    return widget.isFocused() && MinecraftClient.getInstance().getNavigationType().isKeyboard();
  }
}
