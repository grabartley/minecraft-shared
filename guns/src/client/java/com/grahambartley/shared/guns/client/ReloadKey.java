package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.ReloadPayload;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;

public final class ReloadKey {

  private static final List<KeyBinding> KEYS = new CopyOnWriteArrayList<>();

  private ReloadKey() {}

  public static KeyBinding register(final KeyBinding key) {
    final KeyBinding registered = GunKeys.register(key);
    track(registered);
    return registered;
  }

  @Deprecated
  public static void watch(final KeyBinding key) {
    track(key);
  }

  private static void track(final KeyBinding key) {
    if (!KEYS.contains(key)) {
      KEYS.add(key);
    }
  }

  static void tick() {
    boolean pressed = false;
    for (final KeyBinding key : KEYS) {
      while (key.wasPressed()) {
        pressed = true;
      }
    }
    if (pressed && GunKeys.holdingGun() && ClientPlayNetworking.canSend(ReloadPayload.ID)) {
      ClientPlayNetworking.send(ReloadPayload.INSTANCE);
    }
  }
}
