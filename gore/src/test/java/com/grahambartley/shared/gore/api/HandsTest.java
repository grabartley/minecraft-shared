package com.grahambartley.shared.gore.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.TestBodies;
import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HandsTest {

  @ParameterizedTest(name = "lost {0}, {1}-handed: fights with {2}")
  @CsvSource({
    "'', RIGHT, RIGHT",
    "RIGHT_ARM, RIGHT, LEFT",
    "LEFT_ARM, RIGHT, RIGHT",
    "LEFT_ARM, LEFT, RIGHT",
    "RIGHT_ARM LEFT_ARM, RIGHT, RIGHT",
    "RIGHT_LEG, LEFT, LEFT"
  })
  @DisplayName("the arm left becomes the fighting arm")
  void mainArm(final String lost, final Arm natural, final Arm expected) {
    assertEquals(expected, Hands.mainArm(natural, TestBodies.lost(lost)));
  }

  @ParameterizedTest(name = "armed {0}, holding {1}, wields it {2}, wields kit {3}: {4}")
  @CsvSource({
    "false, false, false, true, KEEP",
    "true, true, true, true, KEEP",
    "true, false, false, true, DRAW",
    "true, true, false, true, DRAW",
    "true, true, false, false, EMPTY",
    "true, false, false, false, KEEP"
  })
  @DisplayName("an armed hunter draws its kit weapon in a hand that can wield it, or fights bare")
  void grip(
      final boolean armed,
      final boolean holding,
      final boolean wieldsHeld,
      final boolean wieldsKit,
      final Hands.Grip grip) {
    assertEquals(grip, Hands.grip(armed, holding, wieldsHeld, wieldsKit));
  }

  @ParameterizedTest(name = "lost {0}, emptying {1}: {2}")
  @CsvSource({
    "'', false, true",
    "RIGHT_ARM, false, false",
    "RIGHT_ARM, true, true",
    "RIGHT_ARM LEFT_ARM, false, false"
  })
  @DisplayName("only a body with both arms takes something into the off hand")
  void holdsOffHand(final String lost, final boolean emptying, final boolean holds) {
    assertEquals(holds, Hands.holdsOffHand(TestBodies.lost(lost), emptying));
  }
}
