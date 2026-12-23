package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.Skill;
import java.util.Optional;
import net.minecraft.util.Identifier;

record SkillView(
    Identifier id, Skill skill, int rank, SkillState state, Optional<LearnRefusal> refusal) {

  static SkillView of(
      final Identifier id,
      final Skill skill,
      final int rank,
      final Optional<LearnRefusal> refusal) {
    return new SkillView(id, skill, rank, SkillState.of(rank, refusal), refusal);
  }

  boolean isAvailable() {
    return state == SkillState.AVAILABLE;
  }

  boolean isOwnedPower() {
    return rank > 0 && skill.power().isPresent();
  }
}
