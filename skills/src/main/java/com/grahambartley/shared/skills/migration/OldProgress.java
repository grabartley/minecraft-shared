package com.grahambartley.shared.skills.migration;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PoolProgress;
import java.util.ArrayList;
import java.util.List;

final class OldProgress {

  private OldProgress() {}

  static PoolProgress merge(final PoolProgress current, final PoolProgress old) {
    final List<LearnedSkill> learned = new ArrayList<>(old.learned());
    current.learned().stream().filter(rank -> !old.owns(rank.skill())).forEach(learned::add);
    final PoolProgress merged =
        old.withEarned(old.earned() + current.earned())
            .withGiven(old.given() + current.given())
            .withExperience(old.experience() + current.experience())
            .withLearned(learned)
            .withNotes(current.notes().withMissingFrom(old.notes()))
            .withRevision(Math.min(old.revision(), current.revision()));
    return current.bar().map(merged::withBar).orElse(merged);
  }
}
