package com.grahambartley.shared.gore.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LegacySettingsTest {

  private static final LegacySettings OLD =
      LegacySettings.of(
          "old-mod.json",
          "dismemberment",
          Map.of(
              "enabled", "enabled",
              "humanBleedSeconds", "bleedSeconds",
              "severChance", "severChance"));

  private static JsonObject json(final String text) {
    return JsonParser.parseString(text).getAsJsonObject();
  }

  @Test
  @DisplayName("an old key is read into the module setting it names")
  void reads() {
    final GoreSettings read =
        OLD.read(
            json(
                "{\"dismemberment\": {\"enabled\": false, \"humanBleedSeconds\": 45,"
                    + " \"severChance\": 22.6, \"vampireBleedSeconds\": 20}}"),
            GoreSettings.DEFAULT);
    assertEquals(
        GoreSettings.DEFAULT
            .with(GoreSetting.ENABLED, 0)
            .with(GoreSetting.BLEED_SECONDS, 45)
            .with(GoreSetting.SEVER_CHANCE, 23),
        read);
  }

  @Test
  @DisplayName("an old value of the wrong kind is skipped")
  void wrongKind() {
    assertEquals(
        GoreSettings.DEFAULT,
        OLD.read(
            json("{\"dismemberment\": {\"enabled\": 1, \"humanBleedSeconds\": \"long\"}}"),
            GoreSettings.DEFAULT));
  }

  @Test
  @DisplayName("an old value out of bounds is clamped")
  void clamped() {
    assertEquals(
        600,
        OLD.read(json("{\"dismemberment\": {\"humanBleedSeconds\": 9000}}"), GoreSettings.DEFAULT)
            .bleedSeconds());
  }

  @Test
  @DisplayName("a file without the old section changes nothing")
  void missingSection() {
    assertEquals(GoreSettings.DEFAULT, OLD.read(json("{\"other\": {}}"), GoreSettings.DEFAULT));
  }

  @Test
  @DisplayName("naming a module setting that does not exist fails at once")
  void unknownSetting() {
    final Map<String, String> keys = Map.of("vampireRegrowMinutes", "regrowMinutes");
    assertThrows(
        IllegalArgumentException.class, () -> LegacySettings.of("old.json", "section", keys));
  }
}
