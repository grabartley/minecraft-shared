package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillStrokeTest {

  @Test
  @DisplayName("A dashed stroke keeps its width, colour and textures")
  void dashed() {
    final SkillStroke solid = SkillStroke.solid(2, 0xFF112233);
    assertFalse(solid.isDashed());
    assertTrue(solid.dashed(3, 1).isDashed());
    assertEquals(new SkillStroke(2, 3, 1, 0xFF112233, Optional.empty()), solid.dashed(3, 1));
    final SkillStroke chalk =
        SkillStroke.textured(2, Identifier.of("test:across"), Identifier.of("test:down"));
    assertEquals(chalk.sprites(), chalk.dashed(4, 2).sprites());
  }

  @Test
  @DisplayName("A stroke with no width, or with a dash but no gap, is refused")
  void refuses() {
    assertThrows(IllegalArgumentException.class, () -> SkillStroke.solid(0, -1));
    final SkillStroke solid = SkillStroke.solid(1, -1);
    assertThrows(IllegalArgumentException.class, () -> solid.dashed(3, 0));
    assertThrows(IllegalArgumentException.class, () -> solid.dashed(0, 3));
    assertThrows(IllegalArgumentException.class, () -> solid.dashed(-1, 3));
  }
}
