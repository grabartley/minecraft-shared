package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BonesTest {

  @ParameterizedTest
  @CsvSource({
    "right_arm, left_arm",
    "left_leg, right_leg",
    "item_right, item_left",
    "body, body",
    "root, root",
    "bright_lamp, bright_lamp",
    "cleft_right, cleft_left"
  })
  @DisplayName("a mirrored bone is the same one on the other side")
  void mirrored(final String bone, final String other) {
    assertEquals(other, Bones.mirrored(bone));
  }

  @ParameterizedTest
  @CsvSource({
    "right_arm, true, false",
    "item_left, false, true",
    "left_hand, false, true",
    "right_leg, false, false",
    "body, false, false"
  })
  @DisplayName("an arm owns its arm, hand and item bones")
  void ofArm(final String bone, final boolean right, final boolean left) {
    assertEquals(right, Bones.ofArm(bone, Arm.RIGHT));
    assertEquals(left, Bones.ofArm(bone, Arm.LEFT));
  }
}
