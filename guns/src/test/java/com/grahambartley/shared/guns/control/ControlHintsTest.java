package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.text.KeybindTextContent;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControlHintsTest {

  private static Stream<String> keys(final Text text) {
    if (text.getContent() instanceof KeybindTextContent key) {
      return Stream.of(key.getKey());
    }
    return text.getContent() instanceof TranslatableTextContent line
        ? Arrays.stream(line.getArgs()).flatMap(arg -> keys((Text) arg))
        : Stream.empty();
  }

  @Test
  @DisplayName("the first page names the player's fire, aim and reload keys")
  void shooting() {
    assertEquals(
        List.of("key.attack", "key.use", "key.gb_guns.reload"),
        keys(ControlHints.shooting(true)).toList());
  }

  @Test
  @DisplayName("a gun the reload key does not load names holding use instead")
  void heldReload() {
    assertEquals(
        List.of("key.attack", "key.use", "key.use"), keys(ControlHints.shooting(false)).toList());
  }

  @Test
  @DisplayName("the second page names the player's interact, inspect and bash keys")
  void handling() {
    assertEquals(
        List.of("key.gb_guns.interact", "key.gb_guns.inspect", "key.gb_guns.bash"),
        keys(ControlHints.handling()).toList());
  }
}
