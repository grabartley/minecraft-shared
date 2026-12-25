package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.api.FireAction;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunTriggerTest {

  @ParameterizedTest(name = "{0}: {1}, {2}")
  @CsvSource(
      delimiter = '|',
      value = {
        "{} | SEMI | HOLD",
        "{\"action\": \"semi\"} | SEMI | HOLD",
        "{\"action\": \"burst\"} | BURST | HOLD",
        "{\"action\": \"pump\"} | PUMP | HOLD",
        "{\"action\": \"bolt\"} | BOLT | HOLD",
        "{\"trigger_controls\": \"press\"} | SEMI | PRESS",
        "{\"action\": \"automatic\", \"trigger_controls\": \"hold\"} | AUTOMATIC | HOLD"
      })
  @DisplayName("a gun is semi automatic and worked by holding unless its file says otherwise")
  void reads(final String json, final FireAction action, final TriggerControls controls) {
    assertEquals(
        new GunTrigger(action, controls),
        GunTrigger.CODEC
            .codec()
            .parse(JsonOps.INSTANCE, JsonParser.parseString(json))
            .getOrThrow());
  }
}
