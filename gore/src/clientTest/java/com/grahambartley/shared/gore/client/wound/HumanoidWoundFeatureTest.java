package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HumanoidWoundFeatureTest {

  @Test
  @DisplayName("wounds are drawn only on a visible body that has lost a part")
  void drawn() {
    assertTrue(HumanoidWoundFeature.drawn(EnumSet.of(BodyPart.LEFT_ARM), false));
    assertFalse(HumanoidWoundFeature.drawn(EnumSet.of(BodyPart.LEFT_ARM), true));
    assertFalse(HumanoidWoundFeature.drawn(EnumSet.noneOf(BodyPart.class), false));
  }

  @Test
  @DisplayName("every lost limb gets a stump, but a lost head leaves only its neck wound")
  void stumps() {
    assertEquals(
        List.of(BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG),
        HumanoidWoundFeature.stumps(
            EnumSet.of(BodyPart.HEAD, BodyPart.LEFT_LEG, BodyPart.RIGHT_ARM)));
    assertEquals(List.of(), HumanoidWoundFeature.stumps(EnumSet.of(BodyPart.HEAD)));
  }
}
