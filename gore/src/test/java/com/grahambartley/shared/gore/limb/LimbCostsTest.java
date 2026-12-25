package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbCostsTest {

  @ParameterizedTest(name = "{0}: speed {1}, jump {2}, attack {3}, reach {4}, step {5}, sprint {6}")
  @CsvSource({
    "'', 0, 0, 0, 0, 0, true",
    "ONE_LEG, -0.4, -0.1, 0, 0, 0, false",
    "MAIN_ARM, 0, 0, -0.25, 0, 0, true",
    "ONE_LEG MAIN_ARM, -0.4, -0.1, -0.25, 0, 0, false",
    "OFF_ARM, 0, 0, 0, 0, 0, true",
    "BOTH_ARMS ONE_LEG, -0.4, -0.1, 0, 0, 0, false",
    "BOTH_LEGS, -0.75, -1.0, 0, -0.4, 0.4, false",
    "BOTH_LEGS CRAWL_ONE_ARM OFF_ARM, -0.85, -1.0, 0, -0.4, 0.4, false",
    "BOTH_LEGS CRAWL_NO_ARMS BOTH_ARMS, -0.9, -1.0, 0, -0.4, 0.4, false",
    "REPLACED_LEG, -0.15, 0, 0, 0, 0, true",
    "REPLACED_ARM, 0, 0, -0.15, 0, 0, true",
    "REPLACED_LEG REPLACED_ARM, -0.15, 0, -0.15, 0, 0, true",
    "MAIN_ARM REPLACED_ARM, 0, 0, -0.4, 0, 0, true"
  })
  @DisplayName(
      "the built-in costs slow a one-legged body, drag a legless one, slow the off hand, and a replaced limb a little")
  void total(
      final String losses,
      final float speed,
      final float jump,
      final float attack,
      final float reach,
      final float step,
      final boolean sprint) {
    final LimbCost total = LimbCosts.DEFAULT.total(parse(losses));
    assertEquals(speed, total.movementSpeed(), 1.0E-5F);
    assertEquals(jump, total.jumpStrength(), 1.0E-5F);
    assertEquals(attack, total.attackSpeed(), 1.0E-5F);
    assertEquals(reach, total.reach(), 1.0E-5F);
    assertEquals(step, total.stepHeight(), 1.0E-5F);
    assertEquals(sprint, total.sprint());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "ONE_LEG",
    "BOTH_LEGS",
    "CRAWL_ONE_ARM",
    "CRAWL_NO_ARMS",
    "MAIN_ARM",
    "OFF_ARM",
    "BOTH_ARMS",
    "REPLACED_LEG",
    "REPLACED_ARM"
  })
  @DisplayName("a loss the table leaves out costs nothing")
  void leftOut(final LimbLoss loss) {
    assertEquals(LimbCost.NONE, new LimbCosts(Map.of()).total(List.of(loss)));
  }

  private static List<LimbLoss> parse(final String losses) {
    return Arrays.stream(losses.split(" "))
        .filter(name -> !name.isEmpty())
        .map(LimbLoss::valueOf)
        .toList();
  }
}
