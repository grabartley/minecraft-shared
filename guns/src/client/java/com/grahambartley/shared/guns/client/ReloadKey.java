package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.guns.network.ReloadPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class ReloadKey {

  private static KeyBinding key;

  private ReloadKey() {}

  static void register() {
    key =
        GunKeys.register(
            new KeyBinding(
                GunKeyNames.RELOAD, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, GunKeys.CATEGORY));
  }

  static void tick() {
    boolean pressed = false;
    while (key.wasPressed()) {
      pressed = true;
    }
    if (pressed && GunKeys.holdingGun() && ClientPlayNetworking.canSend(ReloadPayload.ID)) {
      ClientPlayNetworking.send(ReloadPayload.INSTANCE);
    }
  }

  static boolean bound() {
    return !key.isUnbound();
  }

  static Text name() {
    return key.getBoundKeyLocalizedText();
  }
}
