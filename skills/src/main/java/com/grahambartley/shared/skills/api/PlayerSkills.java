package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.effect.ActiveSkills;
import com.grahambartley.shared.skills.learn.SkillLearning;
import com.grahambartley.shared.skills.progress.Earning;
import com.grahambartley.shared.skills.progress.Forgetting;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class PlayerSkills {

  private PlayerSkills() {}

  public static PoolProgress progress(final PlayerEntity player, final SkillPool pool) {
    return SkillProgress.get(player, pool);
  }

  public static Map<Identifier, SkillRank> active(final PlayerEntity player) {
    return ActiveSkills.of(player);
  }

  public static Optional<SkillRank> active(final PlayerEntity player, final Identifier skill) {
    return Optional.ofNullable(active(player).get(skill));
  }

  public static List<Double> values(final PlayerEntity player, final Identifier value) {
    return ActiveSkills.values(active(player).values(), value);
  }

  public static double value(final PlayerEntity player, final Identifier value) {
    return values(player, value).stream().mapToDouble(Double::doubleValue).sum();
  }

  public static int addExperience(
      final ServerPlayerEntity player, final SkillPool pool, final double amount) {
    return gainExperience(player, pool, amount).points();
  }

  public static ExperienceGain gainExperience(
      final ServerPlayerEntity player, final SkillPool pool, final double amount) {
    return Earning.award(player, pool, amount);
  }

  public static void givePoints(
      final ServerPlayerEntity player, final SkillPool pool, final int points) {
    if (points < 0) {
      throw new IllegalArgumentException("Points to give must be 0 or more: " + points);
    }
    update(
        player,
        pool,
        progress ->
            progress.withGiven(
                (int) Math.min(PoolProgress.MAX_POINTS, (long) progress.given() + points)));
  }

  public static List<LearnedSkill> takePoints(
      final ServerPlayerEntity player, final SkillPool pool, final int points) {
    if (points < 0) {
      throw new IllegalArgumentException("Points to take must be 0 or more: " + points);
    }
    return Forgetting.save(
        player, pool, Forgetting.take(progress(player, pool), points, pool.curve(player)));
  }

  public static List<LearnedSkill> forgetAll(
      final ServerPlayerEntity player, final SkillPool pool) {
    return Forgetting.save(player, pool, Forgetting.all(progress(player, pool)));
  }

  public static List<LearnedSkill> clear(final ServerPlayerEntity player, final SkillPool pool) {
    return Forgetting.save(player, pool, Forgetting.clear(progress(player, pool), pool.revision()));
  }

  public static Optional<LearnRefusal> refusal(final PlayerEntity player, final Identifier skill) {
    return SkillLearning.refusal(player, skill, SkillLearning.nextRank(player, skill));
  }

  public static Optional<LearnRefusal> learn(
      final ServerPlayerEntity player, final Identifier skill) {
    return SkillLearning.learn(player, skill, SkillLearning.nextRank(player, skill));
  }

  public static void update(
      final ServerPlayerEntity player,
      final SkillPool pool,
      final UnaryOperator<PoolProgress> change) {
    final PoolProgress before = progress(player, pool);
    SkillProgress.save(player, pool, change.apply(before).withRevision(before.revision()));
  }
}
