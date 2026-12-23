package com.grahambartley.shared.skills.migration;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;

final class OldProgress {

  private OldProgress() {}

  static Map<SkillPool, PoolProgress> merge(
      final ServerPlayerEntity player, final Map<SkillPool, PoolProgress> old) {
    final Map<SkillPool, PoolProgress> merged = new HashMap<>(old);
    merged.replaceAll(
        (pool, progress) ->
            SkillProgress.all(player).containsKey(pool.id())
                ? merge(SkillProgress.get(player, pool), progress)
                : progress);
    return merged;
  }

  static PoolProgress merge(final PoolProgress current, final PoolProgress old) {
    final List<LearnedSkill> learned = new ArrayList<>();
    old.learned().stream()
        .filter(rank -> old.rank(rank.skill()) >= current.rank(rank.skill()))
        .forEach(learned::add);
    current.learned().stream()
        .filter(rank -> current.rank(rank.skill()) > old.rank(rank.skill()))
        .forEach(learned::add);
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
