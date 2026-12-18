package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.TestBodies;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LimbLossesTest {

  @ParameterizedTest(name = "lost {0}, {1}-handed, flying {2}: {3}")
  @CsvSource({
    "'', RIGHT, false, ''",
    "RIGHT_LEG, RIGHT, false, ONE_LEG",
    "LEFT_LEG, LEFT, false, ONE_LEG",
    "RIGHT_LEG, RIGHT, true, ''",
    "RIGHT_ARM, RIGHT, false, MAIN_ARM",
    "LEFT_ARM, RIGHT, false, OFF_ARM",
    "LEFT_ARM, LEFT, false, MAIN_ARM",
    "RIGHT_ARM, LEFT, false, OFF_ARM",
    "RIGHT_ARM LEFT_ARM, RIGHT, false, BOTH_ARMS",
    "RIGHT_ARM LEFT_ARM LEFT_LEG, RIGHT, true, BOTH_ARMS",
    "RIGHT_ARM LEFT_LEG, RIGHT, true, MAIN_ARM",
    "RIGHT_ARM LEFT_LEG, RIGHT, false, ONE_LEG MAIN_ARM",
    "RIGHT_LEG*, RIGHT, false, REPLACED_LEG",
    "RIGHT_LEG* LEFT_LEG*, RIGHT, false, REPLACED_LEG",
    "RIGHT_LEG*, RIGHT, true, ''",
    "RIGHT_ARM*, RIGHT, false, REPLACED_ARM",
    "LEFT_ARM*, RIGHT, false, ''",
    "LEFT_ARM*, LEFT, false, REPLACED_ARM",
    "RIGHT_ARM LEFT_ARM*, RIGHT, false, MAIN_ARM REPLACED_ARM",
    "RIGHT_ARM* LEFT_LEG, RIGHT, false, ONE_LEG REPLACED_ARM",
    "RIGHT_LEG LEFT_LEG, RIGHT, false, BOTH_LEGS",
    "RIGHT_LEG LEFT_LEG, RIGHT, true, ''",
    "RIGHT_LEG LEFT_LEG LEFT_ARM, RIGHT, false, BOTH_LEGS CRAWL_ONE_ARM OFF_ARM",
    "RIGHT_LEG LEFT_LEG RIGHT_ARM LEFT_ARM, RIGHT, false, BOTH_LEGS CRAWL_NO_ARMS BOTH_ARMS",
    "RIGHT_LEG LEFT_LEG*, RIGHT, false, ONE_LEG REPLACED_LEG"
  })
  @DisplayName(
      "a lost leg slows a body on the ground, a lost sword arm moves the fight across, and a replaced limb costs a little")
  void losses(final String lost, final Arm natural, final boolean flying, final String expected) {
    assertEquals(losses(expected), LimbLosses.of(TestBodies.lost(lost), natural, flying));
  }

  private static Set<LimbLoss> losses(final String names) {
    return Arrays.stream(names.split(" "))
        .filter(name -> !name.isEmpty())
        .map(LimbLoss::valueOf)
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(LimbLoss.class)));
  }
}
