package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.Skill;
import java.util.Optional;
import net.minecraft.util.Identifier;

record SkillView(
    Identifier id, Skill skill, int rank, State state, Optional<LearnRefusal> refusal) {

  static SkillView of(
      final Identifier id,
      final Skill skill,
      final int rank,
      final Optional<LearnRefusal> refusal) {
    return new SkillView(id, skill, rank, State.of(rank, refusal), refusal);
  }

  boolean isAvailable() {
    return state == State.AVAILABLE;
  }

  boolean isOwnedPower() {
    return rank > 0 && skill.power().isPresent();
  }

  enum State {
    LEARNED("learned"),
    AVAILABLE("available"),
    LOCKED("locked");

    private final String key;

    State(final String name) {
      this.key = "gb_skills.screen.state." + name;
    }

    static State of(final int rank, final Optional<LearnRefusal> refusal) {
      if (refusal.isEmpty()) {
        return AVAILABLE;
      }
      return rank > 0 ? LEARNED : LOCKED;
    }

    String translationKey() {
      return key;
    }
  }
}
