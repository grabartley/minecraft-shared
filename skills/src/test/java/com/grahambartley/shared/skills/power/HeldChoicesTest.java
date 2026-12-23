package com.grahambartley.shared.skills.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PowerAim;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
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

  @Test
  @DisplayName("An effect that chooses again gets the new choice, and the others keep theirs")
  void next() {
    final List<PowerAim> aims =
        List.of(
            PowerAim.ready(() -> {}),
            PowerAim.choose("cow", Text.empty()),
            PowerAim.choose("pig", Text.empty()));
    assertEquals(
        List.of(Optional.of("husk"), Optional.of("cow"), Optional.of("pig")),
        HeldChoices.next(
            aims, List.of(Optional.of("husk"), Optional.of("sheep"), Optional.empty())));
  }
}
