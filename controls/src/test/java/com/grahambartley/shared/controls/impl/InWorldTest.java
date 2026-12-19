package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InWorldTest {

  @Test
  @DisplayName("holds in the world and nowhere else")
  void holds() {
    assertTrue(InWorld.INSTANCE.holds(FakeSituation.world()));
    assertFalse(InWorld.INSTANCE.holds(FakeSituation.inScreen(Object.class)));
    assertFalse(InWorld.INSTANCE.holds(FakeSituation.nowhere()));
  }

  @Test
  @DisplayName("excludes every open screen and nothing else")
  void excludes() {
    assertTrue(InWorld.INSTANCE.excludes(new ScreenOpen(Object.class)));
    assertFalse(InWorld.INSTANCE.excludes(new HoldingTag(FakeSituation.GUNS)));
    assertFalse(InWorld.INSTANCE.excludes(InWorld.INSTANCE));
  }

  @Test
  @DisplayName("implies only itself")
  void implies() {
    assertTrue(InWorld.INSTANCE.implies(InWorld.INSTANCE));
    assertFalse(InWorld.INSTANCE.implies(new ScreenOpen(Object.class)));
  }
}
