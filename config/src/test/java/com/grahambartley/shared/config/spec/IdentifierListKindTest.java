package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Optional;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IdentifierListKindTest {

  private static final Identifier STONE = Identifier.ofVanilla("stone");
  private static final Identifier TORCH = Identifier.ofVanilla("torch");

  private final IdentifierListKind kind = new IdentifierListKind(RegistryKeys.ITEM);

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
}
