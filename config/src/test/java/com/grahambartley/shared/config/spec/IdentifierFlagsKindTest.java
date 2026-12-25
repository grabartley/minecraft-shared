package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireValue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class IdentifierFlagsKindTest {

  private static final Identifier BARREL = Identifier.ofVanilla("barrel");
  private static final Identifier CHEST = Identifier.ofVanilla("chest");
  private static final Identifier MISSING = Identifier.of("other_mod", "crate");

  private final IdentifierFlagsKind kind = new IdentifierFlagsKind(RegistryKeys.BLOCK);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  private static Map<Identifier, Boolean> flags(final int count) {
    final Map<Identifier, Boolean> flags = new HashMap<>();
    for (int index = 0; index < count; index++) {
      flags.put(Identifier.ofVanilla("block_" + index), true);
    }
    return flags;
  }

  @Test
  @DisplayName("a value is sorted by id and cannot be changed")
  void sortedAndFixed() {
    final Map<Identifier, Boolean> value =
        kind.normalise(Map.of(CHEST, true, MISSING, true, BARREL, false));
    assertEquals(List.of(BARREL, CHEST, MISSING), List.copyOf(value.keySet()));
    assertThrows(UnsupportedOperationException.class, () -> value.put(BARREL, true));
  }

  @Test
  @DisplayName("a JSON object of ids is read and written, with ids no loaded mod has kept")
  void json() {
    final Map<Identifier, Boolean> value = Map.of(CHEST, true, MISSING, false);
    assertEquals(
        Optional.of(value),
        kind.fromJson(JsonParser.parseString("{\"chest\": true, \"other_mod:crate\": false}")));
    assertEquals(
        JsonParser.parseString("{\"minecraft:chest\": true, \"other_mod:crate\": false}"),
        kind.toJson(value));
  }

  @Test
  @DisplayName("an entry that cannot be read is left out and named, and the rest is kept")
  void unusableEntries() {
    final var json =
        JsonParser.parseString(
            "{\"chest\": true, \"Not Valid\": true, \"barrel\": 1, \"minecraft:\": true}");
    assertEquals(Optional.of(Map.of(CHEST, true)), kind.fromJson(json));
    assertEquals(List.of("Not Valid", "barrel", "minecraft:"), kind.unusable(json));
  }

  @Test
  @DisplayName("an id written twice keeps the first value and names the entry that disagrees")
  void contradictingEntries() {
    final var json = JsonParser.parseString("{\"chest\": true, \"minecraft:chest\": false}");
    assertEquals(Optional.of(Map.of(CHEST, true)), kind.fromJson(json));
    assertEquals(List.of("minecraft:chest"), kind.unusable(json));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"chest\"", "[\"chest\"]", "true"})
  @DisplayName("anything but a JSON object is the wrong type")
  void wrongType(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  static Stream<Arguments> typed() {
    return Stream.of(
        Arguments.of("chest=true", Optional.of(Map.of(CHEST, true))),
        Arguments.of(
            "chest=true, minecraft:barrel=false", Optional.of(Map.of(CHEST, true, BARREL, false))),
        Arguments.of("chest=true barrel=false", Optional.of(Map.of(CHEST, true, BARREL, false))),
        Arguments.of("chest=true,minecraft:chest=true", Optional.of(Map.of(CHEST, true))),
        Arguments.of("chest=true,minecraft:chest=false", Optional.empty()),
        Arguments.of("none", Optional.of(Map.of())),
        Arguments.of("chest", Optional.empty()),
        Arguments.of(",", Optional.empty()),
        Arguments.of("chest=maybe", Optional.empty()),
        Arguments.of("chest=true=false", Optional.empty()),
        Arguments.of("=true", Optional.empty()),
        Arguments.of("Bad=true", Optional.empty()),
        Arguments.of("", Optional.empty()));
  }

  @ParameterizedTest(name = "\"{0}\"")
  @MethodSource("typed")
  @DisplayName("commands take id=true or id=false split by commas or spaces, or none")
  void parsing(final String text, final Optional<Map<Identifier, Boolean>> expected) {
    assertEquals(expected, kind.parse(text));
  }

  @Test
  @DisplayName("the text of a value reads back as the same value")
  void text() {
    final Map<Identifier, Boolean> value = Map.of(CHEST, true, BARREL, false);
    assertEquals("minecraft:barrel=false,minecraft:chest=true", kind.text(value));
    assertEquals(Optional.of(value), kind.parse(kind.text(value)));
    assertEquals("none", kind.text(Map.of()));
  }

  @Test
  @DisplayName("the value shows every id with its flag and the hint counts the default")
  void wording() {
    final Map<Identifier, Boolean> value = Map.of(CHEST, true, BARREL, false);
    assertEquals(
        "minecraft:barrel=false, minecraft:chest=true",
        kind.shown(value, SettingUnit.NONE, "x").getString());
    assertEquals("None", kind.shown(Map.of(), SettingUnit.NONE, "x").getString());
    assertEquals("Default 2 chosen", kind.hint(value, SettingUnit.NONE, "x").getString());
  }

  @Test
  @DisplayName("more ids than the network takes are refused on edit and trimmed on load")
  void tooMany() {
    final Map<Identifier, Boolean> over = flags(ConfigWire.MAX_IDS + 1);
    assertTrue(kind.problem(over, SettingUnit.NONE).isPresent());
    assertEquals(ConfigWire.MAX_IDS, kind.normalise(over).size());
    assertTrue(kind.problem(flags(ConfigWire.MAX_IDS), SettingUnit.NONE).isEmpty());
  }

  @Test
  @DisplayName("an id with nothing after its colon is refused on edit and dropped on sync")
  void namelessId() {
    final Map<Identifier, Boolean> flags = Map.of(CHEST, true, Identifier.ofVanilla(""), true);
    assertEquals(
        Optional.of("The id minecraft: has no name after the colon"),
        kind.problem(flags, SettingUnit.NONE).map(Text::getString));
    assertEquals(Map.of(CHEST, true), kind.normalise(flags));
  }

  @Test
  @DisplayName("a value goes to the wire and back, and another kind of value is refused")
  void wire() {
    final Map<Identifier, Boolean> value = Map.of(CHEST, true, BARREL, false);
    assertEquals(Optional.of(value), kind.fromWire(kind.toWire(value)));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Ids(List.of(CHEST))));
  }
}
