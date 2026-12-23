package com.grahambartley.shared.skills.progress;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillEvents;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Forgetting {

  public record Result(PoolProgress progress, List<LearnedSkill> forgotten) {}

  private Forgetting() {}

  public static Result all(final PoolProgress progress) {
    return keepFirst(progress, 0);
  }

  public static Result clear(final PoolProgress progress, final int revision) {
    return new Result(PoolProgress.EMPTY.withRevision(revision), all(progress).forgotten());
  }

  public static Result take(final PoolProgress progress, final int points, final PointCurve curve) {
    final int fromEarned = Math.min(points, progress.earned());
    final int fromGiven = Math.min(points - fromEarned, progress.given());
    final PoolProgress poorer =
        progress
            .withEarned(progress.earned() - fromEarned)
            .withGiven(progress.given() - fromGiven)
            .withExperience(
                progress.experience()
                    * curve.cost(progress.earned() - fromEarned)
                    / curve.cost(progress.earned()));
    final int left = poorer.earned() + poorer.given();
    int kept = poorer.learned().size();
    int spent = poorer.spent();
    while (kept > 0 && spent > left) {
      kept--;
      spent -= poorer.learned().get(kept).paid();
    }
    return keepFirst(poorer, kept);
  }

  public static Result upgrade(final PoolProgress progress, final int revision) {
    final Result refunded = all(progress);
    return new Result(refunded.progress().withRevision(revision), refunded.forgotten());
  }

  public static List<LearnedSkill> save(
      final ServerPlayerEntity player, final SkillPool pool, final Result result) {
    SkillProgress.save(player, pool, result.progress());
    if (!result.forgotten().isEmpty()) {
      SkillEvents.SKILLS_FORGOTTEN.invoker().forgotten(player, pool, result.forgotten());
    }
    return result.forgotten();
  }

  private static Result keepFirst(final PoolProgress progress, final int count) {
    final List<LearnedSkill> learned = progress.learned();
    final List<LearnedSkill> forgotten = learned.subList(count, learned.size()).reversed();
    PoolProgress next = progress.withLearned(learned.subList(0, count));
    if (progress.bar().isPresent()) {
      PowerBar bar = progress.bar().get();
      for (final LearnedSkill rank : forgotten) {
        if (!next.owns(rank.skill())) {
          bar = bar.without(rank.skill());
        }
      }
      next = next.withBar(bar);
    }
    return new Result(next, List.copyOf(forgotten));
  }
}
