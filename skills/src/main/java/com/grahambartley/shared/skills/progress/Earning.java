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

  record Award(PoolProgress after, double kept) {}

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
    final Award award = add(before, amount, pool.curve(player), wanted);
    final PoolProgress after = award.after();
    if (after.equals(before)) {
      return ExperienceGain.NONE;
    }
    SkillProgress.save(player, pool, after);
    SkillEvents.EXPERIENCE_GAINED.invoker().gained(player, pool, amount);
    final int points = after.earned() - before.earned();
    if (points > 0) {
      SkillEvents.POINTS_EARNED.invoker().earned(player, pool, points);
    }
    return new ExperienceGain(award.kept(), points);
  }

  static Award add(
      final PoolProgress progress, final double amount, final PointCurve curve, final int wanted) {
    if (amount <= 0.0 || isFull(progress, progress.earned(), wanted)) {
      return new Award(progress, 0.0);
    }
    int earned = progress.earned();
    double experience = progress.experience() + amount;
    double lost = 0.0;
    while (experience >= curve.cost(earned)) {
      experience -= curve.cost(earned);
      earned++;
      if (isFull(progress, earned, wanted)) {
        lost = Math.min(amount, experience);
        experience = 0.0;
        break;
      }
    }
    return new Award(progress.withEarned(earned).withExperience(experience), amount - lost);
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
