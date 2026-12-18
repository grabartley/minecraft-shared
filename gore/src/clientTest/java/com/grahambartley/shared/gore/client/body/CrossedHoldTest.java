package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CrossedHoldTest {

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"HEAD", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("with both arms the item stays in the crossed hands")
  void bothArms(final BodyPart lost) {
    assertEquals(CrossedHold.CROSSED, CrossedHold.of(BodyState.WHOLE.cut(lost, 0L, 0), false));
  }

  @Test
  @DisplayName("with one arm the item moves into the hand that is left")
  void oneArm() {
    assertEquals(
        CrossedHold.LEFT_HAND,
        CrossedHold.of(BodyState.WHOLE.cut(BodyPart.RIGHT_ARM, 0L, 0), false));
    assertEquals(
        CrossedHold.RIGHT_HAND,
        CrossedHold.of(BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 0L, 0), false));
  }

  @Test
  @DisplayName("with no arms nothing is held")
  void noArms() {
    assertEquals(
        CrossedHold.NONE,
        CrossedHold.of(
            BodyState.WHOLE.cut(BodyPart.RIGHT_ARM, 0L, 0).cut(BodyPart.LEFT_ARM, 0L, 0), false));
  }

  @Test
  @DisplayName("an item at the mouth follows the head, not the arms")
  void atMouth() {
    assertEquals(CrossedHold.NONE, CrossedHold.of(BodyState.WHOLE.cut(BodyPart.HEAD, 0L, 0), true));
    assertEquals(
        CrossedHold.CROSSED,
        CrossedHold.of(
            BodyState.WHOLE.cut(BodyPart.RIGHT_ARM, 0L, 0).cut(BodyPart.LEFT_ARM, 0L, 0), true));
  }

  @Test
  @DisplayName("a replaced arm still holds")
  void replacedArm() {
    assertEquals(
        CrossedHold.CROSSED, CrossedHold.of(BodyState.WHOLE.fit(BodyPart.RIGHT_ARM, 0L), false));
  }
}
