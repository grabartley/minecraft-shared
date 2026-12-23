package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillBackdropTest {

  @Test
  @DisplayName("A tile with no size is refused")
  void refuses() {
    final Identifier planks = Identifier.of("test:planks");
    assertThrows(IllegalArgumentException.class, () -> SkillBackdrop.tiled(planks, 0, 16));
    assertThrows(IllegalArgumentException.class, () -> SkillBackdrop.tiled(planks, 16, -1));
  }
}
