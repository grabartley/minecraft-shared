package com.grahambartley.shared.gore.sever;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BodyRuleTest {

  private static boolean loads(final String json) {
    return BodyRule.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).isSuccess();
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource(
      delimiter = '|',
      value = {
        "{\"maimable\":true} | true",
        "{\"maimable\":false} | true",
        "{\"maimable\":false,\"cutting\":\"marked\"} | true",
        "{\"maimable\":true,\"only_when_staggered\":true,\"chance_scale\":0.5} | true",
        "{\"maimable\":true,\"chance_scale\":0} | true",
        "{} | false",
        "{\"maimable\":true,\"chance_scale\":1.5} | false",
        "{\"maimable\":true,\"chance_scale\":-0.1} | false",
        "{\"maimable\":true,\"cutting\":\"teeth\"} | false",
        "{\"maimable\":false,\"only_when_staggered\":true} | false",
        "{\"maimable\":false,\"chance_scale\":0.5} | false",
        "{\"maimable\":true,\"stands_when_maimed\":true} | true",
        "{\"maimable\":false,\"stands_when_maimed\":true} | false"
      })
  @DisplayName("a body rule says whether it can be maimed, and only a maimable body takes limits")
  void parses(final String json, final boolean expected) {
    assertEquals(expected, loads(json));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      value = {
        "{\"maimable\":true} | true, false, 1.0, WEAPON, false, false",
        "{\"maimable\":true,\"only_when_staggered\":true,\"chance_scale\":0.5,\"cutting\":\"all\",\"bites_without_arms\":true,\"stands_when_maimed\":true} | true, true, 0.5, ALL, true, true",
        "{\"maimable\":false,\"cutting\":\"marked\"} | false, false, 1.0, MARKED, false, false"
      })
  @DisplayName(
      "every field of a body rule reads by its data name, and a missing field takes its default")
  void fields(final String json, final String expected) {
    final String[] parts = expected.split(", ");
    assertEquals(
        new BodyRule(
            Boolean.parseBoolean(parts[0]),
            Boolean.parseBoolean(parts[1]),
            Float.parseFloat(parts[2]),
            Cutting.valueOf(parts[3]),
            Boolean.parseBoolean(parts[4]),
            Boolean.parseBoolean(parts[5])),
        BodyRule.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
  }
}
