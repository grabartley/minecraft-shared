package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunKeyNames;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class InteractKey {

  public static final String ID = GunKeyNames.INTERACT;

  private static KeyBinding key;

  private InteractKey() {}

  static void register() {
    key =
        GunKeys.register(
            new KeyBinding(ID, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, GunKeys.CATEGORY),
            GunKeys.MAIN_HAND_CONDITIONS);
  }

  static void tick(final MinecraftClient client) {
    if (key == null) {
      return;
    }
    while (key.wasPressed()) {
      GunInput.interact(client);
    }
  }
}
