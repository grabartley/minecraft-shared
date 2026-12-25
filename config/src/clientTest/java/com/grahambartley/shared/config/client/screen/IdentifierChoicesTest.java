package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.client.screen.IdentifierChoices.Choice;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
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
  private final DeclaredSetting<List<Identifier>> allowList =
      DeclaredSetting.identifierAllowList("allowed", RegistryKeys.ITEM, List.of());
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

  @Test
  @DisplayName("an empty allow list shows every id on")
  void allowsAll() {
    final IdentifierChoices<List<Identifier>> choices = IdentifierChoices.of(allowList, List.of());
    assertTrue(choices.allowsAll());
    assertEquals(Choice.ON, choices.get(STONE));
    assertEquals("gb_config.list.all", key(choices.summary()));
    assertEquals(Optional.empty(), choices.problem());
    assertEquals(List.of(), choices.value());
  }

  @Test
  @DisplayName("a restricted allow list needs at least one id on")
  void restricts() {
    final IdentifierChoices<List<Identifier>> choices = IdentifierChoices.of(allowList, List.of());
    choices.allowAll(false);
    assertEquals(Choice.OFF, choices.get(STONE));
    assertEquals(
        Optional.of("gb_config.reason.nothing_allowed"),
        choices.problem().map(IdentifierChoicesTest::key));
    choices.set(STONE, Choice.ON);
    assertEquals(Optional.empty(), choices.problem());
    assertEquals(List.of(STONE), choices.value());
  }

  @Test
  @DisplayName("allowing everything and going back keeps the ids that were on")
  void allowAllKeepsChoices() {
    final IdentifierChoices<List<Identifier>> choices =
        IdentifierChoices.of(allowList, List.of(CHEST));
    assertFalse(choices.allowsAll());
    choices.allowAll(true);
    assertEquals(List.of(), choices.value());
    choices.allowAll(false);
    assertEquals(List.of(CHEST), choices.value());
  }

  @Test
  @DisplayName("a plain list and a map can be empty and never allow everything")
  void onlyAllowListsAllowAll() {
    for (final IdentifierChoices<?> choices :
        List.of(IdentifierChoices.of(list, List.of()), IdentifierChoices.of(flags, Map.of()))) {
      assertFalse(choices.canAllowAll());
      assertFalse(choices.allowsAll());
      assertEquals(Optional.empty(), choices.problem());
      assertEquals("gb_config.list.none", key(choices.summary()));
      assertThrows(IllegalStateException.class, () -> choices.allowAll(true));
    }
  }

  @Test
  @DisplayName("the button counts the chosen ids, or says all once everything is allowed")
  void summaryCounts() {
    final IdentifierChoices<List<Identifier>> allowed =
        IdentifierChoices.of(allowList, List.of(CHEST));
    assertEquals(Text.translatable("gb_config.list.chosen", 1), allowed.summary());
    allowed.allowAll(true);
    assertEquals(Text.translatable("gb_config.list.all"), allowed.summary());
    assertEquals(
        Text.translatable("gb_config.list.chosen", 2),
        IdentifierChoices.of(list, List.of(CHEST, STONE)).summary());
    assertEquals(
        Text.translatable("gb_config.list.chosen", 3),
        IdentifierChoices.of(flags, Map.of(CHEST, true, STONE, false, BARREL, true)).summary());
  }

  @ParameterizedTest(name = "{1} in {0} uses {2}")
  @CsvSource({
    "minecraft:enchantment, minecraft:sharpness, enchantment.minecraft.sharpness",
    "minecraft:worldgen/biome, minecraft:plains, biome.minecraft.plains",
    "a_mod:trick, a_mod:cards/shuffle, trick.a_mod.cards.shuffle"
  })
  @DisplayName("an entry is named by its registry's translation key, or its id without one")
  void names(final String registry, final String id, final String key) {
    final Text name =
        IdentifierChoices.name(RegistryKey.ofRegistry(Identifier.of(registry)), Identifier.of(id));
    final TranslatableTextContent content = (TranslatableTextContent) name.getContent();
    assertEquals(key, content.getKey());
    assertEquals(id, content.getFallback());
  }

  private static String key(final Text text) {
    return ((TranslatableTextContent) text.getContent()).getKey();
  }
}
