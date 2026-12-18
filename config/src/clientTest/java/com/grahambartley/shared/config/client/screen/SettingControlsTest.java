package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.spec.Setting;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SettingControlsTest {

  private static final Setting<Integer> POSITIVE = Setting.integer("positive", 5, 0, 99999);
  private static final Setting<Integer> SIGNED = Setting.integer("signed", 5, -99999, 99999);
  private static final Setting<Double> FRACTION = Setting.decimal("fraction", 1, 0, 9999, 0.5);
  private static final Setting<Double> SIGNED_FRACTION =
      Setting.decimal("signed_fraction", 1, -9999, 9999, 0.5);

  static Stream<Arguments> typed() {
    return Stream.of(
        Arguments.of(POSITIVE, "", true),
        Arguments.of(POSITIVE, "120", true),
        Arguments.of(POSITIVE, "-1", false),
        Arguments.of(POSITIVE, "1.5", false),
        Arguments.of(POSITIVE, "1a", false),
        Arguments.of(SIGNED, "-", true),
        Arguments.of(SIGNED, "-12", true),
        Arguments.of(SIGNED, "1-2", false),
        Arguments.of(FRACTION, "2.5", true),
        Arguments.of(FRACTION, ".5", true),
        Arguments.of(FRACTION, "-2.5", false),
        Arguments.of(FRACTION, "2.5.1", false),
        Arguments.of(SIGNED_FRACTION, "-2.5", true),
        Arguments.of(SIGNED_FRACTION, "2e3", false));
  }

  @ParameterizedTest(name = "{0} accepts \"{1}\": {2}")
  @MethodSource("typed")
  @DisplayName("a number field only lets through text that can become a number in its range")
  void allowed(final Setting<?> setting, final String text, final boolean expected) {
    assertEquals(expected, SettingControls.allowed(setting).test(text));
  }

  @Test
  @DisplayName("a setting that is not a number has no text field")
  void notANumber() {
    assertThrows(
        IllegalArgumentException.class, () -> SettingControls.allowed(Setting.bool("flag", true)));
  }
}
