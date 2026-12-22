package com.grahambartley.shared.animation.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClipHandTest {

  @ParameterizedTest
  @CsvSource({
    "AS_AUTHORED, RIGHT, RIGHT, false",
    "AS_AUTHORED, LEFT, RIGHT, false",
    "MAIN, RIGHT, RIGHT, false",
    "MAIN, LEFT, LEFT, false",
    "OFF, RIGHT, LEFT, false",
    "OFF, LEFT, RIGHT, false",
    "ONLY_MAIN, LEFT, LEFT, true",
    "ONLY_OFF, RIGHT, LEFT, true"
  })
  @DisplayName("a clip plays on the arm that holds the item, for left and right handed players")
  void arm(final ClipHand hand, final Arm mainArm, final Arm played, final boolean oneArm) {
    assertEquals(played, hand.arm(mainArm));
    assertEquals(oneArm, hand.oneArm());
  }

  @Test
  @DisplayName("a hand gives the clip hand that goes with it")
  void ofHand() {
    assertEquals(ClipHand.MAIN, ClipHand.of(Hand.MAIN_HAND));
    assertEquals(ClipHand.OFF, ClipHand.of(Hand.OFF_HAND));
    assertEquals(ClipHand.ONLY_MAIN, ClipHand.only(Hand.MAIN_HAND));
    assertEquals(ClipHand.ONLY_OFF, ClipHand.only(Hand.OFF_HAND));
  }
}
