package com.grahambartley.shared.controls.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HeldKeysTest {

  @Test
  @DisplayName("the binding chosen on press is the one released, even if the choice changes")
  void releasesTheChosenBinding() {
    final HeldKeys<String, String> held = new HeldKeys<>();
    assertEquals(Optional.of("reload"), held.press("R", () -> Optional.of("reload")));
    assertEquals(Optional.of("reload"), held.release("R"));
    assertEquals(Optional.empty(), held.release("R"));
  }

  @Test
  @DisplayName("a second press while held keeps the first binding and does not choose again")
  void repeatKeepsHolder() {
    final HeldKeys<String, String> held = new HeldKeys<>();
    held.press("R", () -> Optional.of("reload"));
    assertEquals(
        Optional.of("reload"),
        held.press(
            "R",
            () -> {
              fail("chose again while held");
              return Optional.empty();
            }));
    assertEquals(Optional.of("reload"), held.holder("R"));
  }

  @Test
  @DisplayName("a press nothing wins is not held")
  void nothingChosen() {
    final HeldKeys<String, String> held = new HeldKeys<>();
    assertEquals(Optional.empty(), held.press("R", Optional::empty));
    assertFalse(held.holder("R").isPresent());
    assertEquals(Optional.of("power"), held.press("R", () -> Optional.of("power")));
  }

  @Test
  @DisplayName("each key is held on its own, and clear forgets them all")
  void keysAreSeparate() {
    final HeldKeys<String, String> held = new HeldKeys<>();
    held.press("R", () -> Optional.of("reload"));
    held.press("V", () -> Optional.of("talk"));
    assertEquals(Optional.of("talk"), held.release("V"));
    assertEquals(Optional.of("reload"), held.holder("R"));
    held.clear();
    assertEquals(Optional.empty(), held.holder("R"));
  }
}
