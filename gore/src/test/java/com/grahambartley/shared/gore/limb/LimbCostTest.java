package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbCostTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      value = {
        "{}|0|0|0|0|0|true",
        "{\"movement_speed\":-0.4,\"sprint\":false}|-0.4|0|0|0|0|false",
        "{\"jump_strength\":-0.1,\"attack_speed\":-0.25}|0|-0.1|-0.25|0|0|true",
        "{\"reach\":-0.4,\"step_height\":0.4}|0|0|0|-0.4|0.4|true"
      })
  @DisplayName("a cost left out of the data costs nothing")
  void reads(
      final String json,
      final float speed,
      final float jump,
      final float attack,
      final float reach,
      final float step,
      final boolean sprint) {
    assertEquals(
        new LimbCost(speed, jump, attack, reach, step, sprint),
        LimbCost.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      value = {
        "{\"movement_speed\":0.5}",
        "{\"attack_speed\":-1.5}",
        "{\"reach\":0.2}",
        "{\"step_height\":-0.1}",
        "{\"step_height\":1.5}"
      })
  @DisplayName(
      "a cost that would speed a body up, take more than all of it, or lift it past a block is refused")
  void refuses(final String json) {
    assertTrue(
        LimbCost.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error().isPresent());
  }

  @ParameterizedTest(name = "{0} + {1} = {2}, sprint {3} and {4}: {5}")
  @CsvSource({
    "-0.4, -0.1, -0.5, true, true, true",
    "-0.4, -0.4, -0.8, false, true, false",
    "-0.7, -0.6, -1.0, true, false, false"
  })
  @DisplayName("costs add up, never past the whole, and any one of them can bar sprinting")
  void adds(
      final float first,
      final float second,
      final float total,
      final boolean firstSprint,
      final boolean secondSprint,
      final boolean sprint) {
    final LimbCost sum =
        new LimbCost(first, first, first, first, 0.0F, firstSprint)
            .plus(new LimbCost(second, second, second, second, 0.0F, secondSprint));
    assertEquals(new LimbCost(total, total, total, total, 0.0F, sprint), sum);
  }

  @ParameterizedTest(name = "{0} + {1}: {2}")
  @CsvSource({"0, 0, 0", "0.4, 0, 0.4", "0.4, 0.4, 0.8", "0.7, 0.6, 1.0"})
  @DisplayName("extra step heights add up, never past one block")
  void steps(final float first, final float second, final float total) {
    assertEquals(
        total,
        new LimbCost(0.0F, 0.0F, 0.0F, 0.0F, first, true)
            .plus(new LimbCost(0.0F, 0.0F, 0.0F, 0.0F, second, true))
            .stepHeight(),
        1.0E-5F);
  }

  @ParameterizedTest(name = "reach {0}, spread {1}: loses {2}")
  @CsvSource({"0, 0.83, 0", "-0.4, 0.83, 0.332", "-1.0, 0.83, 0.83", "-0.4, 0, 0"})
  @DisplayName("a shorter reach takes its share off a mob's strike spread")
  void reachLoss(final float reach, final double spread, final double loss) {
    assertEquals(loss, new LimbCost(0.0F, 0.0F, 0.0F, reach, 0.0F, true).reachLoss(spread), 1.0E-5);
  }

  @ParameterizedTest(name = "attack speed {0}: {1} ticks becomes {2}")
  @CsvSource({"0, 20, 20", "-0.25, 20, 27", "-0.5, 20, 40", "-1.0, 20, 200"})
  @DisplayName("a slower attack speed stretches a mob's wait between blows")
  void cooldown(final float attackSpeed, final int base, final int expected) {
    assertEquals(expected, new LimbCost(0.0F, 0.0F, attackSpeed, 0.0F, 0.0F, true).cooldown(base));
  }
}
