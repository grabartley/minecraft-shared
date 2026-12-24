package com.grahambartley.shared.skills.progress;

import com.grahambartley.shared.skills.api.ExperienceGain;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillEvents;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class Earning {

  static final int NO_CAP = Integer.MAX_VALUE;

  private Earning() {}

  public static ExperienceGain award(
      final ServerPlayerEntity player, final SkillPool pool, final double amount) {
    if (!Double.isFinite(amount) || amount < 0.0) {
      throw new IllegalArgumentException("Experience must be 0 or more: " + amount);
    }
    if (!pool.isEnabled(player)) {
      return ExperienceGain.NONE;
    }
    final PoolProgress before = SkillProgress.get(player, pool);
    final int wanted =
        pool.isCapped() ? pointsWanted(SkillData.of(player.getWorld()), pool.id(), before) : NO_CAP;
    final PointCurve curve = pool.curve(player);
    final PoolProgress after = add(before, amount, curve, wanted);
    if (after.equals(before)) {
      return ExperienceGain.NONE;
    }
    SkillProgress.save(player, pool, after);
    SkillEvents.EXPERIENCE_GAINED.invoker().gained(player, pool, amount);
    final int points = after.earned() - before.earned();
    if (points > 0) {
      SkillEvents.POINTS_EARNED.invoker().earned(player, pool, points);
    }
    return new ExperienceGain(kept(before, after, amount, curve), points);
  }

  static PoolProgress add(
      final PoolProgress progress, final double amount, final PointCurve curve, final int wanted) {
    if (amount <= 0.0 || isFull(progress, progress.earned(), wanted)) {
      return progress;
    }
    int earned = progress.earned();
    double experience = progress.experience() + amount;
    while (experience >= curve.cost(earned)) {
      experience -= curve.cost(earned);
      earned++;
      if (isFull(progress, earned, wanted)) {
        experience = 0.0;
        break;
      }
    }
    return progress.withEarned(earned).withExperience(experience);
  }

  static double kept(
      final PoolProgress before,
      final PoolProgress after,
      final double amount,
      final PointCurve curve) {
    double kept = after.experience() - before.experience();
    for (int earned = before.earned(); earned < after.earned(); earned++) {
      kept += curve.cost(earned);
    }
    return Math.min(amount, kept);
  }

  static int pointsWanted(
      final SkillData data, final Identifier pool, final PoolProgress progress) {
    int wanted = 0;
    for (final Map.Entry<Identifier, Skill> entry : data.skills().entrySet()) {
      final Skill skill = entry.getValue();
      final boolean counts =
          data.branchOf(skill).filter(SkillBranch::learnable).isPresent()
              && data.treeOf(skill).map(SkillTree::pool).filter(pool::equals).isPresent();
      if (counts) {
        for (int rank = progress.rank(entry.getKey()); rank < skill.maxRank(); rank++) {
          wanted += skill.ranks().get(rank).cost();
        }
      }
    }
    return wanted;
  }

  private static boolean isFull(final PoolProgress progress, final int earned, final int wanted) {
    return earned >= PoolProgress.MAX_POINTS
        || earned + progress.given() - progress.spent() >= wanted;
  }
}
