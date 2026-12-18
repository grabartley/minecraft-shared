package com.grahambartley.shared.testmod;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class TestModTest {

  @Test
  void idsLiveInTheModNamespace() {
    Identifier id = TestMod.id("marker");

    assertEquals(TestMod.MOD_ID, id.getNamespace());
    assertEquals("marker", id.getPath());
    assertEquals(id, TestMod.MARKER_ID);
  }
}
