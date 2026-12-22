package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BoolKindTest {

  private final BoolKind kind = new BoolKind();

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("only JSON booleans are read")
  void readsOnlyBooleans() {
    assertEquals(Optional.of(true), kind.fromJson(JsonParser.parseString("true")));
    assertEquals(Optional.of(false), kind.fromJson(JsonParser.parseString("false")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"true\"", "1", "0", "null", "[]", "{}"})
  @DisplayName("strings, numbers and other JSON are the wrong type")
  void refusesOtherJson(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  @Test
  @DisplayName("commands accept true, false, on and off in any case")
  void parses() {
    assertEquals(Optional.of(true), kind.parse("On"));
    assertEquals(Optional.of(false), kind.parse("FALSE"));
    assertEquals(Optional.empty(), kind.parse("yes"));
  }

  @Test
  @DisplayName("values show as vanilla ON and OFF and the hint names the default")
  void shownWithVanillaWords() {
    assertEquals("ON", kind.shown(true, SettingUnit.NONE, "x").getString());
    assertEquals("Default OFF", kind.hint(false, SettingUnit.NONE, "x").getString());
  }

  @Test
  @DisplayName("a value goes to the wire and back, and other wire kinds are refused")
  void wire() {
    assertEquals(Optional.of(true), kind.fromWire(kind.toWire(true)));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Whole(1)));
    assertEquals(kind.toJson(false), JsonParser.parseString("false"));
  }
}
