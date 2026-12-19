package com.grahambartley.shared.controls.client.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.impl.InWorld;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class BindingConditionsTest {

  @Test
  @DisplayName("a binding declared nowhere, such as a vanilla one, has no conditions")
  void undeclaredHasNone() {
    assertEquals(Set.of(), BindingConditions.of(binding("key.gb_controls.conditions_test.other")));
  }

  @Test
  @DisplayName("a declared binding keeps a copy of its conditions")
  void keepsCopy() {
    final KeyBinding power = binding("key.gb_controls.conditions_test.power");
    final Set<Condition> declared = new HashSet<>(Set.of(InWorld.INSTANCE));
    BindingConditions.declare(power, declared);
    declared.clear();
    assertEquals(Set.of(InWorld.INSTANCE), BindingConditions.of(power));
  }

  private static KeyBinding binding(final String id) {
    return new KeyBinding(
        id, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.gb_controls.test");
  }
}
