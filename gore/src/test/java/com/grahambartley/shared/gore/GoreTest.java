package com.grahambartley.shared.gore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoreTest {

  @Test
  @DisplayName("ids live under the module's own mod id")
  void id() {
    assertEquals(Identifier.of("grahambartley_gore", "body"), Gore.id("body"));
  }
}
