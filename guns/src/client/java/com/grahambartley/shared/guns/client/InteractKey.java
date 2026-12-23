package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.guns.effect.LightSwitch;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

final class InteractKey {

  static final Set<Condition> CONDITIONS =
      Set.of(
          Conditions.inWorld(),
          Conditions.anyOf(
              GunKeys.GUN_IN_MAIN_HAND, new HoldingGunWhen(InteractKey::offHandLight)));

  private static KeyBinding key;

  private InteractKey() {}

  static void register() {
    key =
        GunKeys.register(
            new KeyBinding(
                GunKeyNames.INTERACT, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, GunKeys.CATEGORY),
            CONDITIONS);
  }

  static boolean offHandLight() {
    final LivingEntity player = MinecraftClient.getInstance().player;
    return player != null && LightSwitch.fitted(player, Hand.OFF_HAND);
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
