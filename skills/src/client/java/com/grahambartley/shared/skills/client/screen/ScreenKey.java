package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillKeys;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

final class ScreenKey {

  private boolean waiting;

  void closedTheScreen() {
    waiting = true;
  }

  boolean opens(final boolean pressed, final boolean down) {
    waiting = waiting && down;
    return pressed && !waiting;
  }

  static OptionalInt codeWhileDown() {
    final InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(SkillKeys.screen());
    return key.getCategory() == InputUtil.Type.KEYSYM
            && !key.equals(InputUtil.UNKNOWN_KEY)
            && InputUtil.isKeyPressed(
                MinecraftClient.getInstance().getWindow().getHandle(), key.getCode())
        ? OptionalInt.of(key.getCode())
        : OptionalInt.empty();
  }
}
