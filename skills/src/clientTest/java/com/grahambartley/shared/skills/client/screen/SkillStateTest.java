package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.LearnRefusal;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillStateTest {

  @Test
  @DisplayName("A skill is learnable when nothing refuses it, else learned or locked by its rank")
  void states() {
    assertEquals(SkillState.AVAILABLE, SkillState.of(0, Optional.empty()));
    assertEquals(SkillState.AVAILABLE, SkillState.of(1, Optional.empty()));
    assertEquals(SkillState.LEARNED, SkillState.of(2, Optional.of(LearnRefusal.ALREADY_LEARNED)));
    assertEquals(SkillState.LEARNED, SkillState.of(1, Optional.of(LearnRefusal.TOO_FEW_POINTS)));
    assertEquals(SkillState.LOCKED, SkillState.of(0, Optional.of(LearnRefusal.TOO_FEW_POINTS)));
  }
}
