package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.LearnRefusal;
import java.util.Optional;

enum SkillState {
  LEARNED("learned"),
  AVAILABLE("available"),
  LOCKED("locked");

  private final String key;

  SkillState(final String name) {
    this.key = "gb_skills.screen.state." + name;
  }

  static SkillState of(final int rank, final Optional<LearnRefusal> refusal) {
    if (refusal.isEmpty()) {
      return AVAILABLE;
    }
    return rank > 0 ? LEARNED : LOCKED;
  }

  String translationKey() {
    return key;
  }
}
