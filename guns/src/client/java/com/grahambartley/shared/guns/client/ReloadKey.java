package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.network.ReloadPayload;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;

public final class ReloadKey {

  static final Condition HOLDING_GUN = Conditions.holdingItem(GunItem.class);

  static final Set<Condition> CONDITIONS = Set.of(Conditions.inWorld(), HOLDING_GUN);

  private static final List<KeyBinding> KEYS = new CopyOnWriteArrayList<>();

  private ReloadKey() {}

  public static KeyBinding register(final KeyBinding key) {
    final KeyBinding registered = Controls.register(key, CONDITIONS.toArray(Condition[]::new));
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
    if (pressed
        && HOLDING_GUN.holds(Controls.situation())
        && ClientPlayNetworking.canSend(ReloadPayload.ID)) {
      ClientPlayNetworking.send(ReloadPayload.INSTANCE);
    }
  }
}
