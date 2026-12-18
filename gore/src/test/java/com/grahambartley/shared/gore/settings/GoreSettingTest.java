package com.grahambartley.shared.gore.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class GoreSettingTest {

  @ParameterizedTest
  @EnumSource(GoreSetting.class)
  @DisplayName("every setting is found by its own key")
  void byKey(final GoreSetting setting) {
    assertEquals(Optional.of(setting), GoreSetting.byKey(setting.key()));
  }

  @Test
  @DisplayName("a key no setting has finds nothing")
  void unknownKey() {
    assertEquals(Optional.empty(), GoreSetting.byKey("humanBleedSeconds"));
  }

  @Test
  @DisplayName("no two settings share a key")
  void uniqueKeys() {
    assertEquals(
        GoreSetting.values().length,
        Arrays.stream(GoreSetting.values()).map(GoreSetting::key).distinct().count());
  }

  @ParameterizedTest(name = "{0} {1} is kept as {2}")
  @CsvSource({
    "SEVER_CHANCE, -5, 0",
    "SEVER_CHANCE, 40, 40",
    "SEVER_CHANCE, 101, 100",
    "STRONG_BLOW, 0, 1",
    "MASSIVE_BLOW, 0, 1",
    "BADLY_HURT, 200, 100",
    "BLEED_SECONDS, 601, 600",
    "BLEED_PULSE_SECONDS, 0, 1",
    "BLEED_PULSE_SECONDS, 61, 60",
    "ENABLED, 7, 1",
    "PLAYERS_MAIMED, -1, 0"
  })
  @DisplayName("a value outside a setting's bounds is pulled back inside them")
  void clamp(final GoreSetting setting, final int value, final int kept) {
    assertEquals(kept, setting.clamp(value));
  }

  @ParameterizedTest(name = "{0} {1} shows as {2}")
  @CsvSource({"ENABLED, 1, true", "PLAYERS_MAIMED, 0, false", "SEVER_CHANCE, 15, 15"})
  @DisplayName("a flag shows as true or false and a number as itself")
  void shown(final GoreSetting setting, final int value, final String shown) {
    assertEquals(shown, setting.shown(value));
  }
}
