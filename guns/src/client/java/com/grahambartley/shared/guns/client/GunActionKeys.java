package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunKeyNames;
import com.grahambartley.shared.guns.network.GunActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class GunActionKeys {

  public static final String INSPECT = GunKeyNames.INSPECT;
  public static final String BASH = GunKeyNames.BASH;

  private static KeyBinding inspect;
  private static KeyBinding bash;

  private GunActionKeys() {}

  static void register() {
    inspect = key(INSPECT, GLFW.GLFW_KEY_I);
    bash = key(BASH, GLFW.GLFW_KEY_Y);
  }

  private static KeyBinding key(final String id, final int code) {
    return GunKeys.register(
        new KeyBinding(id, InputUtil.Type.KEYSYM, code, GunKeys.CATEGORY),
        GunKeys.MAIN_HAND_CONDITIONS);
  }

  static void tick(final MinecraftClient client) {
    send(client, inspect, GunActionPayload.Action.INSPECT);
    send(client, bash, GunActionPayload.Action.BASH);
  }

  private static void send(
      final MinecraftClient client, final KeyBinding key, final GunActionPayload.Action action) {
    while (key.wasPressed()) {
      if (GunInput.controls(client) && ClientPlayNetworking.canSend(GunActionPayload.ID)) {
        ClientPlayNetworking.send(new GunActionPayload(action));
      }
    }
  }
}
