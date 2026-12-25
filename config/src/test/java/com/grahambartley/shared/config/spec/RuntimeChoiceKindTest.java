package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class RuntimeChoiceKindTest {

  private static final String LONGEST = "a".repeat(256);

  private final RuntimeChoiceKind kind = new RuntimeChoiceKind();

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "Webcam", "Studio Microphone (USB)"})
  @DisplayName("a name is kept as it is in the file and on the wire")
  void roundTrips(final String name) {
    assertEquals(Optional.of(name), kind.fromJson(kind.toJson(name)));
    assertEquals(Optional.of(name), kind.fromWire(kind.toWire(name)));
    assertEquals(Optional.empty(), kind.problem(name, SettingUnit.NONE));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1", "true", "[\"Webcam\"]", "{}"})
  @DisplayName("anything but text in the file is the wrong type")
  void wrongType(final String json) {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString(json)));
  }

  @Test
  @DisplayName("a wire value that is not a word is refused")
  void wrongWireType() {
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Flag(true)));
  }

  @Test
  @DisplayName("a name over 256 characters is refused, in the file too")
  void tooLong() {
    final String over = LONGEST + "a";
    assertEquals(Optional.empty(), kind.problem(LONGEST, SettingUnit.NONE));
    assertEquals(Optional.of(LONGEST), kind.fromJson(kind.toJson(LONGEST)));
    assertEquals(
        "Must be at most 256 characters long",
        kind.problem(over, SettingUnit.NONE).orElseThrow().getString());
    assertTrue(kind.fromJson(kind.toJson(over)).isEmpty());
  }

  @ParameterizedTest
  @CsvSource({"default,''", "Webcam,Webcam", "Studio Microphone,Studio Microphone"})
  @DisplayName("the word default stands for no name in commands")
  void typed(final String text, final String value) {
    assertEquals(Optional.of(value), kind.parse(text));
    assertEquals(text, kind.text(value));
  }

  @ParameterizedTest
  @ValueSource(strings = {"Default", "DEFAULT", " default "})
  @DisplayName("the word default is read in any case, with spaces around it")
  void typedDefault(final String text) {
    assertEquals(Optional.of(""), kind.parse(text));
  }

  @ParameterizedTest
  @CsvSource({
    "USB Audio,'USB  Audio '",
    "'USB  Audio ','USB  Audio '",
    "Line In,Line In",
    "'Line  In','Line  In'",
    "Webcam,Webcam",
    "webcam,webcam",
    "default,default"
  })
  @DisplayName("typed text that differs from a known name only in its spaces is that name")
  void typedName(final String text, final String value) {
    assertEquals(
        value,
        kind.typed(text, List.of("USB  Audio ", "Line  In", "Line In", "Webcam", " default")));
  }

  @Test
  @DisplayName("no name reads as its lang line and any other name as itself")
  void shown() {
    final String stem = "config.radio.microphone";
    assertEquals(stem + ".default", kind.shown("", SettingUnit.NONE, stem).getString());
    assertEquals("Webcam", kind.shown("Webcam", SettingUnit.NONE, stem).getString());
  }

  @Test
  @DisplayName(
      "the options are the default, the names, and a saved name that is gone, edited or not")
  void options() {
    final List<String> names = List.of("Webcam", "Headset");
    assertEquals(List.of("", "Webcam", "Headset"), RuntimeChoiceKind.options(names, "", ""));
    assertEquals(
        List.of("", "Webcam", "Headset"), RuntimeChoiceKind.options(names, "Headset", "Webcam"));
    assertEquals(
        List.of("", "Webcam", "Headset", "Unplugged"),
        RuntimeChoiceKind.options(names, "Unplugged", "Unplugged"));
    assertEquals(
        List.of("", "Webcam", "Headset", "Unplugged"),
        RuntimeChoiceKind.options(names, "Unplugged", "Webcam"));
  }
}
