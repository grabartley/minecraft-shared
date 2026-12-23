package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.MinecraftBootstrapExtension;
import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.SkillData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillViewTest {

  private static final SkillData DATA =
      TestData.oneBranch().power("power", 0, "").skill("plain", 1, 1).build();

  @Test
  @DisplayName("Only a power the player has learned is an owned power")
  void ownedPower() {
    assertTrue(ScreenData.skill("power", DATA, 1).isOwnedPower());
    assertFalse(ScreenData.skill("power", DATA, 0).isOwnedPower());
    assertFalse(ScreenData.skill("plain", DATA, 1).isOwnedPower());
  }
}
