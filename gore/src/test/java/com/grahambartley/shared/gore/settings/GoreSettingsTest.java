package com.grahambartley.shared.gore.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GoreSettingsTest {

  private static GoreSettings parse(final String json) {
    return GoreSettings.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
  }

  @Test
  @DisplayName("the defaults are gore on, players maimable and the documented numbers")
  void defaults() {
    assertEquals(new GoreSettings(true, true, 15, 15, 50, 35, 60, 3), GoreSettings.DEFAULT);
  }

  @Test
  @DisplayName("settings written out read back the same")
  void roundTrip() {
    final GoreSettings settings = new GoreSettings(false, false, 40, 20, 60, 25, 30, 5);
    final JsonElement json =
        GoreSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow();
    assertEquals(settings, GoreSettings.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
  }

  @Test
  @DisplayName(
      "every setting is written out, defaults included, so the file shows what can be changed")
  void writesEverySetting() {
    final JsonObject json =
        GoreSettings.CODEC
            .encodeStart(JsonOps.INSTANCE, GoreSettings.DEFAULT)
            .getOrThrow()
            .getAsJsonObject();
    for (final GoreSetting setting : GoreSetting.values()) {
      assertTrue(json.has(setting.key()), setting.key());
    }
  }

  @Test
  @DisplayName("a file that leaves a setting out uses its default")
  void missingFields() {
    assertEquals(
        GoreSettings.DEFAULT.with(GoreSetting.SEVER_CHANCE, 30), parse("{\"severChance\": 30}"));
    assertEquals(GoreSettings.DEFAULT, parse("{}"));
  }

  @Test
  @DisplayName("a number out of bounds in a file is clamped when it loads")
  void clampedOnLoad() {
    final GoreSettings loaded = parse("{\"severChance\": 500, \"bleedPulseSeconds\": 0}");
    assertEquals(100, loaded.severChance());
    assertEquals(1, loaded.bleedPulseSeconds());
  }

  @ParameterizedTest
  @EnumSource(GoreSetting.class)
  @DisplayName("changing one setting changes only that one, within its bounds")
  void with(final GoreSetting setting) {
    final GoreSettings changed = GoreSettings.DEFAULT.with(setting, setting.min());
    for (final GoreSetting other : GoreSetting.values()) {
      assertEquals(
          other == setting ? setting.min() : GoreSettings.DEFAULT.get(other), changed.get(other));
    }
    assertEquals(setting.max(), GoreSettings.DEFAULT.with(setting, setting.max() + 1).get(setting));
  }
}
