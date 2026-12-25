package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class IntegerKindTest {

  private final IntegerKind kind = new IntegerKind(1, 600);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a min above the max is refused")
  void badRange() {
    assertThrows(IllegalArgumentException.class, () -> new IntegerKind(5, 4));
  }

  @Test
  @DisplayName("whole JSON numbers are read raw so the reader can log a clamp")
  void readsRaw() {
    assertEquals(Optional.of(900), kind.fromJson(JsonParser.parseString("900")));
    assertEquals(Optional.of(40), kind.fromJson(JsonParser.parseString("40.0")));
    assertEquals(Optional.of(Integer.MAX_VALUE), kind.fromJson(JsonParser.parseString("1e30")));
    assertEquals(
        Optional.of(Integer.MIN_VALUE), kind.fromJson(JsonParser.parseString("-99999999999")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"40.5", "1e-2147483647", "\"40\"", "true", "[]"})
  @DisplayName("fractions, strings and other JSON are the wrong type")
  void refusesOtherJson(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e2147483649", "-1e2147483649", "1e-2147483648"})
  @DisplayName("a number whose exponent is too extreme to read is the wrong type")
  void refusesUnreadableNumbers(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  @ParameterizedTest
  @CsvSource({
    "1e999999999, 2147483647",
    "-1e999999999, -2147483648",
    "100e2147483647, 2147483647",
    "-100e2147483647, -2147483648",
    "0e2147483647, 0",
    "0e-2147483647, 0",
    "4000e-2, 40"
  })
  @DisplayName("a whole number with any readable exponent is read as the nearest int")
  void readsExtremeWholeNumbers(final String json, final int expected) {
    assertEquals(Optional.of(expected), kind.fromJson(JsonParser.parseString(json)));
  }

  @Test
  @DisplayName("normalising clamps into the range")
  void clamps() {
    assertEquals(600, kind.normalise(900));
    assertEquals(1, kind.normalise(-3));
    assertEquals(40, kind.normalise(40));
  }

  @Test
  @DisplayName("a value out of range is a problem that names the range with its unit")
  void outOfRange() {
    assertEquals(
        "Must be 1 to 600 ticks", kind.problem(601, SettingUnit.TICKS).orElseThrow().getString());
    assertTrue(kind.problem(600, SettingUnit.TICKS).isEmpty());
  }

  @Test
  @DisplayName("a whole number too big to read names the range, other text is not a number")
  void unreadable() {
    assertTrue(kind.parse("99999999999").isEmpty());
    assertEquals(
        "Must be 1 to 600 ticks", kind.unreadable(" 99999999999 ", SettingUnit.TICKS).getString());
    assertEquals(
        "Must be 1 to 600 ticks", kind.unreadable("-99999999999", SettingUnit.TICKS).getString());
    assertEquals("Must be a number", kind.unreadable("12a", SettingUnit.TICKS).getString());
  }

  @Test
  @DisplayName("the hint gives range, unit and default")
  void hint() {
    assertEquals("1 to 600 ticks, default 40", kind.hint(40, SettingUnit.TICKS, "x").getString());
    assertEquals("40 ticks", kind.shown(40, SettingUnit.TICKS, "x").getString());
  }

  @Test
  @DisplayName("text parses with spaces trimmed and the step count spans the range")
  void parsing() {
    assertEquals(Optional.of(12), kind.parse(" 12 "));
    assertEquals(Optional.empty(), kind.parse("1.5"));
    assertEquals(599L, kind.steps());
    assertEquals(4294967295L, new IntegerKind(Integer.MIN_VALUE, Integer.MAX_VALUE).steps());
  }

  @Test
  @DisplayName("a value goes to the wire and back")
  void wire() {
    assertEquals(Optional.of(7), kind.fromWire(kind.toWire(7)));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Fraction(7)));
  }

  @Test
  @DisplayName("the lowest, default and highest values are suggested once each")
  void suggestions() {
    assertEquals(List.of("1", "40", "600"), kind.suggestions(40));
    assertEquals(List.of("1", "600"), kind.suggestions(1));
    assertEquals(List.of("1", "600"), kind.suggestions(600));
  }

  @Test
  @DisplayName("a setting with no upper limit shows and suggests only its lowest value")
  void noUpperLimit() {
    final IntegerKind open = new IntegerKind(2, Integer.MAX_VALUE);
    assertEquals("2 or more blocks, default 5", open.hint(5, SettingUnit.BLOCKS, "x").getString());
    assertEquals(
        "Must be 2 or more blocks", open.problem(1, SettingUnit.BLOCKS).orElseThrow().getString());
    assertTrue(open.problem(Integer.MAX_VALUE, SettingUnit.BLOCKS).isEmpty());
    assertEquals(List.of("2", "5"), open.suggestions(5));
    assertEquals(List.of("2"), open.suggestions(2));
  }

  @Test
  @DisplayName("a number too big to store names the real limit even with no upper limit")
  void tooBigToStore() {
    final IntegerKind open = new IntegerKind(2, Integer.MAX_VALUE);
    assertEquals(
        "Must be 2 to 2147483647 blocks",
        open.unreadable("99999999999", SettingUnit.BLOCKS).getString());
    assertEquals(
        "Must be 2 or more blocks",
        open.unreadable("-99999999999", SettingUnit.BLOCKS).getString());
  }
}
