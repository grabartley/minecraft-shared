package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PowerRefusalTest {

  @Test
  @DisplayName("A mod's own reason has a key in the mod's namespace")
  void ownReason() {
    assertEquals("power_refusal.test.no_blood", new PowerRefusal(id("no_blood")).translationKey());
  }

  @DisplayName("Every reason and key of the module has a text in every language")
  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  void texts(final String language) throws IOException {
    final JsonObject lang;
    try (InputStream file =
        PowerRefusal.class.getResourceAsStream("/assets/gb_skills/lang/" + language + ".json")) {
      lang =
          JsonParser.parseString(new String(file.readAllBytes(), StandardCharsets.UTF_8))
              .getAsJsonObject();
    }
    Stream.concat(
            Stream.of(
                    PowerRefusal.NO_POWER,
                    PowerRefusal.NOT_ON_BAR,
                    PowerRefusal.UNKNOWN_SLOT,
                    PowerRefusal.DEAD,
                    PowerRefusal.SPECTATOR,
                    PowerRefusal.COOLING_DOWN,
                    PowerRefusal.BUSY,
                    PowerRefusal.INTERRUPTED)
                .map(PowerRefusal::translationKey),
            Stream.of(
                "key.categories.gb_skills",
                "key.gb_skills.power_1",
                "key.gb_skills.power_2",
                "key.gb_skills.power_3",
                "key.gb_skills.power_4",
                "key.gb_skills.power_5",
                "key.gb_skills.page",
                "key.gb_skills.screen"))
        .forEach(key -> assertTrue(lang.has(key), key));
  }
}
