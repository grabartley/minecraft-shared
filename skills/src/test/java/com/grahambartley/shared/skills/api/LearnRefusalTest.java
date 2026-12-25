package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LearnRefusalTest {

  @Test
  @DisplayName("A mod's own reason has a key in the mod's namespace")
  void ownReason() {
    assertEquals(
        "skill_refusal.test.needs_stage", new LearnRefusal(id("needs_stage")).translationKey());
  }
}
