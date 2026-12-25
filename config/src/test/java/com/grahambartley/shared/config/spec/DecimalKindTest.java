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

class DecimalKindTest {

  private final DecimalKind kind = new DecimalKind(0.0, 1.0, 0.05);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a range that is not whole steps, a zero step or a non-finite bound is refused")
  void badShapes() {
    assertThrows(IllegalArgumentException.class, () -> new DecimalKind(0, 1, 0.3));
    assertThrows(IllegalArgumentException.class, () -> new DecimalKind(0, 1, 0));
    assertThrows(IllegalArgumentException.class, () -> new DecimalKind(0, Double.NaN, 0.1));
    assertThrows(IllegalArgumentException.class, () -> new DecimalKind(2, 1, 0.1));
  }

  @Test
  @DisplayName("steps map to values without floating point drift")
  void steps() {
    assertEquals(20L, kind.steps());
    assertEquals(10_000_000_000L, new DecimalKind(0, 1.0E9, 0.1).steps());
    assertEquals(0.15, kind.atStep(3));
    assertEquals(0.3, kind.atStep(6));
    assertEquals(6, kind.stepOf(0.3));
    assertEquals(20, kind.stepOf(4.0));
  }

  @Test
  @DisplayName("normalising clamps and snaps to the nearest step")
  void normalises() {
    assertEquals(1.0, kind.normalise(3.0));
    assertEquals(0.0, kind.normalise(-1.0));
    assertEquals(0.35, kind.normalise(0.34));
    assertEquals(0.3, kind.normalise(0.1 + 0.2));
  }

  @Test
  @DisplayName("out of range, off step and non-finite values are problems, never clamped")
  void problems() {
    assertEquals(
        "Must be 0 to 1 seconds", kind.problem(1.5, SettingUnit.SECONDS).orElseThrow().getString());
    assertEquals(
        "Must be a multiple of 0.05",
        kind.problem(0.33, SettingUnit.PERCENT).orElseThrow().getString());
    assertEquals(
        "Must be a number",
        kind.problem(Double.NaN, SettingUnit.PERCENT).orElseThrow().getString());
    assertTrue(kind.problem(0.1 + 0.2, SettingUnit.PERCENT).isEmpty());
  }

  @Test
  @DisplayName("the hint and the shown value use the same figure and unit")
  void wording() {
    assertEquals(
        "0% to 100%, default 90%",
        new DecimalKind(0, 100, 0.5).hint(90.0, SettingUnit.PERCENT, "x").getString());
    assertEquals("0.5 seconds", kind.shown(0.5, SettingUnit.SECONDS, "x").getString());
  }

  @Test
  @DisplayName("JSON numbers are read raw and non-numbers are the wrong type")
  void json() {
    assertEquals(Optional.of(4.0), kind.fromJson(JsonParser.parseString("4")));
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString("\"0.5\"")));
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString("true")));
  }

  @Test
  @DisplayName("text that is not a finite number does not parse")
  void parsing() {
    assertEquals(Optional.of(0.25), kind.parse("0.25"));
    assertEquals(Optional.empty(), kind.parse("NaN"));
    assertEquals(Optional.empty(), kind.parse("Infinity"));
    assertEquals(Optional.empty(), kind.parse("half"));
  }

  @Test
  @DisplayName("a value goes to the wire and back")
  void wire() {
    assertEquals(Optional.of(0.25), kind.fromWire(kind.toWire(0.25)));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Whole(1)));
  }

  @Test
  @DisplayName("the lowest, default and highest values are suggested once each")
  void suggestions() {
    final DecimalKind chance = new DecimalKind(0.0, 100.0, 0.5);
    assertEquals(List.of("0", "90.5", "100"), chance.suggestions(90.5));
    assertEquals(List.of("0", "100"), chance.suggestions(100.0));
  }
}
