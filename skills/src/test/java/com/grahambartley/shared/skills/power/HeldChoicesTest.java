package com.grahambartley.shared.skills.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HeldChoicesTest {

  @Test
  @DisplayName("A choice is held until its time is up")
  void until() {
    final List<Optional<Object>> choice = List.of(Optional.of("husk"), Optional.empty());
    final HeldChoices.Held held = new HeldChoices.Held(choice, 120);
    assertEquals(Optional.of(choice), held.at(119));
    assertEquals(Optional.empty(), held.at(120));
  }
}
