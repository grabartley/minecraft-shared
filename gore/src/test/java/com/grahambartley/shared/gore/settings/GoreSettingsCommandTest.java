package com.grahambartley.shared.gore.settings;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.command.GoreCommand;
import com.grahambartley.shared.gore.command.TestCommands;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GoreSettingsCommandTest {

  private static boolean runs(final String command) {
    return TestCommands.runs(command, GoreCommand.PERMISSION);
  }

  @ParameterizedTest
  @EnumSource(GoreSetting.class)
  @DisplayName("every setting can be read, set to its bounds and reset")
  void everySetting(final GoreSetting setting) {
    final String key = setting.key();
    final String low = setting.flag() ? "false" : Integer.toString(setting.min());
    final String high = setting.flag() ? "true" : Integer.toString(setting.max());
    assertTrue(runs("gore settings get " + key));
    assertTrue(runs("gore settings set " + key + " " + low));
    assertTrue(runs("gore settings set " + key + " " + high));
    assertTrue(runs("gore settings reset " + key));
  }

  @ParameterizedTest
  @EnumSource(
      value = GoreSetting.class,
      names = {"ENABLED", "PLAYERS_MAIMED"},
      mode = EnumSource.Mode.EXCLUDE)
  @DisplayName("a number outside a setting's bounds is refused")
  void outOfBounds(final GoreSetting setting) {
    assertFalse(runs("gore settings set " + setting.key() + " " + (setting.min() - 1)));
    assertFalse(runs("gore settings set " + setting.key() + " " + (setting.max() + 1)));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "gore settings set enabled 1",
        "gore settings set severChance true",
        "gore settings set severChance",
        "gore settings get humanBleedSeconds",
        "gore settings reset vampireRegrowMinutes"
      })
  @DisplayName("a value of the wrong kind, a missing value or an unknown setting does not run")
  void refused(final String command) {
    assertFalse(runs(command));
  }

  @ParameterizedTest
  @ValueSource(strings = {"gore settings", "gore settings reset"})
  @DisplayName("listing every setting and resetting them all need no more arguments")
  void whole(final String command) {
    assertTrue(runs(command));
  }
}
