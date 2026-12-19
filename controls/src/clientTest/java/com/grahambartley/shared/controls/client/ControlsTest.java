package com.grahambartley.shared.controls.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.controls.Conditions;
import java.util.Set;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class ControlsTest {

  @Test
  @DisplayName("a binding registered elsewhere, such as a vanilla one, has no conditions")
  void unknownHasNone() {
    assertEquals(Set.of(), Controls.conditionsOf(binding("key.gb_controls.controls_test.other")));
  }

  @Test
  @DisplayName("a missing condition is refused before the binding is registered")
  void refusesNullCondition() {
    final KeyBinding broken = binding("key.gb_controls.controls_test.broken");
    assertThrows(
        NullPointerException.class, () -> Controls.register(broken, Conditions.inWorld(), null));
    assertEquals(Set.of(), Controls.conditionsOf(broken));
  }

  private static KeyBinding binding(final String id) {
    return new KeyBinding(
        id, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.gb_controls.test");
  }
}
