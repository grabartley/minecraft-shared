package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillKeyNames;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class SkillKeys {

  private static final int[] POWER_KEYS = {
    GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N
  };

  private static final List<KeyBinding> POWERS =
      IntStream.range(0, PowerBar.SLOTS)
          .mapToObj(slot -> register(SkillKeyNames.power(slot), POWER_KEYS[slot]))
          .toList();
  private static final KeyBinding PAGE = register(SkillKeyNames.PAGE, GLFW.GLFW_KEY_PERIOD);
  private static final KeyBinding SCREEN = register(SkillKeyNames.SCREEN, GLFW.GLFW_KEY_K);

  private SkillKeys() {}

  public static KeyBinding power(final int slot) {
    return POWERS.get(slot);
  }

  public static KeyBinding page() {
    return PAGE;
  }

  public static KeyBinding screen() {
    return SCREEN;
  }

  private static KeyBinding register(final String name, final int key) {
    return Controls.register(
        new KeyBinding(name, InputUtil.Type.KEYSYM, key, "key.categories.gb_skills"),
        Conditions.inWorld());
  }
}
