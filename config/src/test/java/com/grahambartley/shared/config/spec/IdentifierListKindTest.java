package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class IdentifierListKindTest {

  private static final Identifier STONE = Identifier.ofVanilla("stone");
  private static final Identifier TORCH = Identifier.ofVanilla("torch");

  private final IdentifierListKind kind =
      new IdentifierListKind(RegistryKeys.ITEM, WhenEmpty.HOLDS_NONE);
  private final IdentifierListKind allowList =
      new IdentifierListKind(RegistryKeys.ITEM, WhenEmpty.ALLOWS_ALL);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a list is a sorted set of ids")
  void sortedSet() {
    assertEquals(List.of(STONE, TORCH), IdentifierListKind.of(List.of(TORCH, STONE, TORCH)));
    assertEquals(List.of(STONE, TORCH), kind.normalise(List.of(TORCH, STONE)));
  }

  static Stream<Arguments> choices() {
    return Stream.of(
        Arguments.of("air is no item choice", Registries.ITEM, "air", false),
        Arguments.of("a torch is an item choice", Registries.ITEM, "torch", true),
        Arguments.of("air is no block choice", Registries.BLOCK, "air", false),
        Arguments.of("cave air is no block choice", Registries.BLOCK, "cave_air", false),
        Arguments.of("void air is no block choice", Registries.BLOCK, "void_air", false),
        Arguments.of("stone is a block choice", Registries.BLOCK, "stone", true),
        Arguments.of("the default entity is a choice", Registries.ENTITY_TYPE, "pig", true));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("choices")
  @DisplayName("every entry of a registry but air can be chosen")
  void choicesLeaveOutAir(
      final String shows, final Registry<?> registry, final String id, final boolean offered) {
    assertEquals(
        offered, IdentifierListKind.choices(registry).anyMatch(Identifier.ofVanilla(id)::equals));
  }

  @Test
  @DisplayName("a JSON array of id strings is read and written")
  void json() {
    assertEquals(
        Optional.of(List.of(TORCH, STONE)),
        kind.fromJson(JsonParser.parseString("[\"torch\", \"minecraft:stone\"]")));
    assertEquals(JsonParser.parseString("[\"minecraft:stone\"]"), kind.toJson(List.of(STONE)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"torch\"", "[1]", "[\"Not Valid\"]", "{}"})
  @DisplayName("anything but an array of valid ids is the wrong type")
  void wrongType(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  @Test
  @DisplayName("commands take ids split by commas or spaces, or none for an empty list")
  void parsing() {
    assertEquals(Optional.of(List.of(STONE, TORCH)), kind.parse("torch, minecraft:stone"));
    assertEquals(Optional.of(List.of(STONE, TORCH)), kind.parse("torch stone"));
    assertEquals(Optional.of(List.of()), kind.parse("none"));
    assertEquals(Optional.empty(), kind.parse("Bad Id"));
    assertEquals("none", kind.text(List.of()));
    assertEquals("minecraft:stone,minecraft:torch", kind.text(List.of(STONE, TORCH)));
  }

  @Test
  @DisplayName("an id with nothing after its colon is refused on edit and dropped on load")
  void namelessId() {
    final List<Identifier> ids = List.of(STONE, Identifier.ofVanilla(""), TORCH);
    assertEquals(
        Optional.of("The id minecraft: has no name after the colon"),
        kind.problem(ids, SettingUnit.NONE).map(Text::getString));
    assertEquals(List.of(STONE, TORCH), kind.normalise(ids));
    assertEquals(Optional.empty(), kind.problem(List.of(STONE, TORCH), SettingUnit.NONE));
  }

  @Test
  @DisplayName("the list shows its ids and the hint counts the default")
  void wording() {
    assertEquals("None", kind.shown(List.of(), SettingUnit.NONE, "x").getString());
    assertEquals(
        "minecraft:stone, minecraft:torch",
        kind.shown(List.of(STONE, TORCH), SettingUnit.NONE, "x").getString());
    assertEquals(
        "Default 2 chosen", kind.hint(List.of(STONE, TORCH), SettingUnit.NONE, "x").getString());
    assertEquals("Default None", kind.hint(List.of(), SettingUnit.NONE, "x").getString());
  }

  @Test
  @DisplayName("a list goes to the wire and comes back as a sorted set")
  void wire() {
    assertEquals(
        Optional.of(List.of(STONE, TORCH)),
        kind.fromWire(new WireValue.Ids(List.of(TORCH, STONE, TORCH))));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Word("torch")));
    assertEquals(new WireValue.Ids(List.of(STONE)), kind.toWire(List.of(STONE)));
  }

  @ParameterizedTest(name = "\"{0}\" reads as {1}")
  @MethodSource("allowListWords")
  @DisplayName("an allow list takes all for an empty list and refuses none")
  void allowListParsing(final String typed, final Optional<List<Identifier>> read) {
    assertEquals(read, allowList.parse(typed));
  }

  static Stream<Arguments> allowListWords() {
    return Stream.of(
        Arguments.of("all", Optional.of(List.of())),
        Arguments.of(" all ", Optional.of(List.of())),
        Arguments.of("none", Optional.empty()),
        Arguments.of("none,", Optional.empty()),
        Arguments.of("all,", Optional.empty()),
        Arguments.of(",", Optional.empty()),
        Arguments.of(" , ,", Optional.empty()),
        Arguments.of("all torch", Optional.empty()),
        Arguments.of("torch,none", Optional.empty()),
        Arguments.of("minecraft:all", Optional.of(List.of(Identifier.ofVanilla("all")))),
        Arguments.of("torch stone", Optional.of(List.of(STONE, TORCH))));
  }

  @ParameterizedTest(name = "{0} reads as {1} and drops {2}")
  @MethodSource("allowListFiles")
  @DisplayName("an allow list keeps the ids it can read and never empties into allowing everything")
  void allowListJson(
      final String json, final Optional<List<Identifier>> read, final List<String> dropped) {
    assertEquals(read, allowList.fromJson(JsonParser.parseString(json)));
    assertEquals(dropped, allowList.unusable(JsonParser.parseString(json)));
  }

  static Stream<Arguments> allowListFiles() {
    return Stream.of(
        Arguments.of("[]", Optional.of(List.of()), List.of()),
        Arguments.of("[\"torch\"]", Optional.of(List.of(TORCH)), List.of()),
        Arguments.of(
            "[\"Not Valid\", \"torch\", 1, \"minecraft:\"]",
            Optional.of(List.of(TORCH)),
            List.of("\"Not Valid\"", "1", "\"minecraft:\"")),
        Arguments.of("[\"all\"]", Optional.empty(), List.of("\"all\"")),
        Arguments.of("[\"none\", \"torch\"]", Optional.of(List.of(TORCH)), List.of("\"none\"")),
        Arguments.of("[\"minecraft:\"]", Optional.empty(), List.of("\"minecraft:\"")),
        Arguments.of("[\"Not Valid\"]", Optional.empty(), List.of("\"Not Valid\"")));
  }

  @Test
  @DisplayName("an empty allow list says it holds everything wherever it shows")
  void allowListWording() {
    assertEquals("all", allowList.text(List.of()));
    assertEquals("All", allowList.shown(List.of(), SettingUnit.NONE, "x").getString());
    assertEquals("Default All", allowList.hint(List.of(), SettingUnit.NONE, "x").getString());
    assertEquals(
        "minecraft:torch", allowList.shown(List.of(TORCH), SettingUnit.NONE, "x").getString());
    assertEquals(
        "Default 1 chosen", allowList.hint(List.of(TORCH), SettingUnit.NONE, "x").getString());
  }
}
