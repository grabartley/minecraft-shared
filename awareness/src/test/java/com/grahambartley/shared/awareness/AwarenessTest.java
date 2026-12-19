package com.grahambartley.shared.awareness;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AwarenessTest {

  @Test
  void idsUseTheModuleNamespace() {
    assertEquals("gb_awareness:sync", Awareness.id("sync").toString());
  }
}
