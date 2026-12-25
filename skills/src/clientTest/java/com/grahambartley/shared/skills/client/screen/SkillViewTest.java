package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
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

  @Test
  @DisplayName("A skill is learnable when nothing refuses it, else learned or locked by its rank")
  void states() {
    assertEquals(SkillView.State.AVAILABLE, SkillView.State.of(0, Optional.empty()));
    assertEquals(SkillView.State.AVAILABLE, SkillView.State.of(1, Optional.empty()));
    assertEquals(
        SkillView.State.LEARNED, SkillView.State.of(2, Optional.of(LearnRefusal.ALREADY_LEARNED)));
    assertEquals(
        SkillView.State.LEARNED, SkillView.State.of(1, Optional.of(LearnRefusal.TOO_FEW_POINTS)));
    assertEquals(
        SkillView.State.LOCKED, SkillView.State.of(0, Optional.of(LearnRefusal.TOO_FEW_POINTS)));
  }
}
