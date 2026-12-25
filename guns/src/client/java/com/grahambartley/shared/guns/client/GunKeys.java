package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.guns.effect.LightSwitch;
import com.grahambartley.shared.guns.network.GunActionPayload;
import com.grahambartley.shared.guns.network.ReloadPayload;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public final class GunKeys {

  public record HoldingGunWhen(BooleanSupplier also) implements Condition {

    @Override
    public boolean holds(final Situation situation) {
      return HOLDING_GUN.holds(situation) && also.getAsBoolean();
    }

    @Override
    public boolean implies(final Condition other) {
      return equals(other) || HOLDING_GUN.implies(other);
    }
  }

  public static final String CATEGORY = "key.categories.gb_guns";

  static final Condition HOLDING_GUN = Conditions.holdingItem(GunItem.class);
  static final Condition GUN_IN_MAIN_HAND = Conditions.holdingInMainHand(GunItem.class);

  static final Set<Condition> CONDITIONS = Set.of(Conditions.inWorld(), HOLDING_GUN);
  static final Set<Condition> MAIN_HAND_CONDITIONS = Set.of(Conditions.inWorld(), GUN_IN_MAIN_HAND);
  static final Set<Condition> INTERACT_CONDITIONS =
      Set.of(
          Conditions.inWorld(),
          Conditions.anyOf(GUN_IN_MAIN_HAND, new HoldingGunWhen(GunKeys::offHandLight)));

  private static KeyBinding reload;
  private static KeyBinding interact;
  private static KeyBinding inspect;
  private static KeyBinding bash;

  private GunKeys() {}

  static void register() {
    reload = key(GunKeyNames.RELOAD, GLFW.GLFW_KEY_R, CONDITIONS);
    interact = key(GunKeyNames.INTERACT, GLFW.GLFW_KEY_O, INTERACT_CONDITIONS);
    inspect = key(GunKeyNames.INSPECT, GLFW.GLFW_KEY_I, MAIN_HAND_CONDITIONS);
    bash = key(GunKeyNames.BASH, GLFW.GLFW_KEY_Y, MAIN_HAND_CONDITIONS);
  }

  private static KeyBinding key(final String id, final int code, final Set<Condition> conditions) {
    return Controls.register(
        new KeyBinding(id, InputUtil.Type.KEYSYM, code, CATEGORY),
        conditions.toArray(Condition[]::new));
  }

  static void tick(final MinecraftClient client) {
    sendReload();
    while (interact.wasPressed()) {
      GunInput.interact(client);
    }
    sendAction(client, inspect, GunActionPayload.Action.INSPECT);
    sendAction(client, bash, GunActionPayload.Action.BASH);
  }

  private static void sendReload() {
    boolean pressed = false;
    while (reload.wasPressed()) {
      pressed = true;
    }
    if (pressed
        && HOLDING_GUN.holds(Controls.situation())
        && ClientPlayNetworking.canSend(ReloadPayload.ID)) {
      ClientPlayNetworking.send(ReloadPayload.INSTANCE);
    }
  }

  private static void sendAction(
      final MinecraftClient client, final KeyBinding key, final GunActionPayload.Action action) {
    while (key.wasPressed()) {
      if (GunInput.controls(client) && ClientPlayNetworking.canSend(GunActionPayload.ID)) {
        ClientPlayNetworking.send(new GunActionPayload(action));
      }
    }
  }

  static KeyBinding reload() {
    return reload;
  }

  static boolean offHandLight() {
    final LivingEntity player = MinecraftClient.getInstance().player;
    return player != null && LightSwitch.fitted(player, Hand.OFF_HAND);
  }
}
