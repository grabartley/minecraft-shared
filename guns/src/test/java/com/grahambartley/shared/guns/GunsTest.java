package com.grahambartley.shared.guns;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunsTest {

  @Test
  @DisplayName("ids live under the module's own mod id")
  void id() {
    assertEquals(Identifier.of("grahambartley_guns", "gun"), Guns.id("gun"));
  }
}
