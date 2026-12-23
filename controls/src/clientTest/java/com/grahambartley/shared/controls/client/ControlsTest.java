package com.grahambartley.shared.controls.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.controls.client.impl.BindingConditions;
import java.util.List;
import java.util.Set;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class ControlsTest {

  @Test
  @DisplayName("a missing condition is refused before the binding is registered")
  void refusesNullCondition() {
    final KeyBinding broken =
        new KeyBinding(
            "key.gb_controls.controls_test.broken",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.gb_controls.test");
    assertThrows(
        NullPointerException.class, () -> Controls.register(broken, Conditions.inWorld(), null));
    assertEquals(List.of(Set.of()), BindingConditions.of(broken));
  }
}
