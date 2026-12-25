package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.client.screen.IdentifierChoices.Choice;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IdentifierChoicesTest {

  private static final Identifier BARREL = Identifier.ofVanilla("barrel");
  private static final Identifier CHEST = Identifier.ofVanilla("chest");
  private static final Identifier STONE = Identifier.ofVanilla("stone");

  private final DeclaredSetting<List<Identifier>> list =
      DeclaredSetting.identifierList("items", RegistryKeys.ITEM, List.of());
  private final DeclaredSetting<Map<Identifier, Boolean>> flags =
      DeclaredSetting.identifierFlags("blocks", RegistryKeys.BLOCK, Map.of());

  @Test
  @DisplayName("a list turns ids on and off")
  void list() {
    final IdentifierChoices<List<Identifier>> choices = IdentifierChoices.of(list, List.of(CHEST));
    assertEquals(List.of(Choice.ON, Choice.OFF), choices.options());
    assertEquals(Choice.ON, choices.get(CHEST));
    assertEquals(Choice.OFF, choices.get(STONE));
    choices.set(STONE, Choice.ON);
    choices.set(CHEST, Choice.OFF);
    assertEquals(List.of(STONE), choices.value());
  }

  @Test
  @DisplayName("flags keep an id off, on, or leave it at the default")
  void flags() {
    final IdentifierChoices<Map<Identifier, Boolean>> choices =
        IdentifierChoices.of(flags, Map.of(CHEST, true, BARREL, false));
    assertEquals(List.of(Choice.DEFAULT, Choice.ON, Choice.OFF), choices.options());
    assertEquals(Choice.ON, choices.get(CHEST));
    assertEquals(Choice.OFF, choices.get(BARREL));
    assertEquals(Choice.DEFAULT, choices.get(STONE));
    choices.set(CHEST, Choice.DEFAULT);
    choices.set(STONE, Choice.OFF);
    assertEquals(Map.of(BARREL, false, STONE, false), choices.value());
    assertEquals(2, choices.count());
  }

  @Test
  @DisplayName("a list shows every id once in order, with ids no loaded mod has")
  void listRows() {
    final Identifier missing = Identifier.of("other_mod", "crate");
    final IdentifierChoices<List<Identifier>> choices =
        IdentifierChoices.of(list, List.of(STONE, missing));
    assertEquals(
        List.of(BARREL, CHEST, missing, STONE), choices.rows(Stream.of(STONE, CHEST, BARREL)));
  }

  @Test
  @DisplayName("ids already in a map come first, each id once, and the rest follow in order")
  void flagRows() {
    final Identifier missing = Identifier.of("other_mod", "crate");
    final IdentifierChoices<Map<Identifier, Boolean>> choices =
        IdentifierChoices.of(flags, Map.of(STONE, true, missing, true));
    assertEquals(
        List.of(missing, STONE, BARREL, CHEST), choices.rows(Stream.of(STONE, CHEST, BARREL)));
  }

  @ParameterizedTest(name = "\"{0}\" finds it: {1}")
  @CsvSource({
    "'', true",
    "crafting, true",
    "CRAFTING TABLE, true",
    "' table ', true",
    "minecraft:crafting_table, true",
    "furnace, false"
  })
  @DisplayName("search matches the name or the id in any case")
  void search(final String typed, final boolean found) {
    assertEquals(
        found,
        IdentifierChoices.matches(
            typed, Text.literal("Crafting Table"), Identifier.ofVanilla("crafting_table")));
  }

  @Test
  @DisplayName("a setting that holds no ids is refused")
  void refusesOtherKinds() {
    final DeclaredSetting<Boolean> plain = DeclaredSetting.bool("plain", true);
    DeclaredSpec.builder("m").section("a", plain).build();
    assertThrows(IllegalArgumentException.class, () -> IdentifierChoices.of(plain, true));
  }
}
