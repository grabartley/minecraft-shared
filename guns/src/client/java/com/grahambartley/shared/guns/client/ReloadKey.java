package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.guns.data.GunTags;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.network.ReloadPayload;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Hand;

public final class ReloadKey {

  private static final List<KeyBinding> KEYS = new CopyOnWriteArrayList<>();

  private ReloadKey() {}

  public static KeyBinding register(final KeyBinding key) {
    final KeyBinding registered =
        Controls.register(key, Conditions.inWorld(), Conditions.holding(GunTags.GUNS));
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

  static void tick(final MinecraftClient client) {
    boolean pressed = false;
    for (final KeyBinding key : KEYS) {
      while (key.wasPressed()) {
        pressed = true;
      }
    }
    if (pressed
        && client.player != null
        && holdsGun(client)
        && ClientPlayNetworking.canSend(ReloadPayload.ID)) {
      ClientPlayNetworking.send(ReloadPayload.INSTANCE);
    }
  }

  private static boolean holdsGun(final MinecraftClient client) {
    for (final Hand hand : Hand.values()) {
      if (client.player.getStackInHand(hand).getItem() instanceof GunItem) {
        return true;
      }
    }
    return false;
  }
}
