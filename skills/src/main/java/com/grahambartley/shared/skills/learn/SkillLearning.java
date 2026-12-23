package com.grahambartley.shared.skills.learn;

import com.grahambartley.shared.skills.api.LearnAttempt;
import com.grahambartley.shared.skills.api.LearnCheck;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillEvents;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillLearning {

  private SkillLearning() {}

  public static void register() {
    PayloadTypeRegistry.playC2S().register(LearnSkillPayload.ID, LearnSkillPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        LearnSkillPayload.ID,
        (payload, context) ->
            learn(context.player(), payload.skill(), payload.rank())
                .ifPresent(refusal -> context.player().sendMessage(refusal.text(), true)));
  }

  public static int nextRank(final PlayerEntity player, final Identifier skill) {
    return attempt(player, skill, 0).map(attempt -> ownedRank(attempt) + 1).orElse(1);
  }

  public static Optional<LearnRefusal> refusal(
      final PlayerEntity player, final Identifier skill, final int rank) {
    return refusal(SkillData.of(player.getWorld()), attempt(player, skill, rank));
  }

  public static Optional<LearnRefusal> learn(
      final ServerPlayerEntity player, final Identifier skill, final int rank) {
    final Optional<LearnAttempt> found = attempt(player, skill, rank);
    final Optional<LearnRefusal> refusal = refusal(SkillData.of(player.getWorld()), found);
    if (refusal.isPresent()) {
      return refusal;
    }
    final LearnAttempt attempt = found.orElseThrow();
    SkillProgress.save(player, attempt.pool(), learned(attempt));
    SkillEvents.SKILL_LEARNED.invoker().learned(player, attempt);
    return Optional.empty();
  }

  static Optional<LearnRefusal> refusal(final SkillData data, final Optional<LearnAttempt> found) {
    if (found.isEmpty()) {
      return Optional.of(LearnRefusal.UNKNOWN_SKILL);
    }
    final LearnAttempt attempt = found.get();
    if (!attempt.branch().learnable()) {
      return Optional.of(LearnRefusal.UNKNOWN_SKILL);
    }
    if (!attempt.pool().isEnabled(attempt.player())) {
      return Optional.of(LearnRefusal.SWITCHED_OFF);
    }
    if (!data.tree(attempt.branch().tree()).orElseThrow().isOpenTo(attempt.player())) {
      return Optional.of(LearnRefusal.TREE_CLOSED);
    }
    final int owned = ownedRank(attempt);
    if (owned >= attempt.skill().maxRank() || attempt.rank() <= owned) {
      return Optional.of(LearnRefusal.ALREADY_LEARNED);
    }
    if (attempt.rank() > attempt.skill().maxRank()) {
      return Optional.of(LearnRefusal.UNKNOWN_SKILL);
    }
    if (attempt.rank() > owned + 1) {
      return Optional.of(LearnRefusal.NEEDS_RANK_BEFORE);
    }
    if (!attempt.skill().requires().stream().allMatch(attempt.progress()::owns)) {
      return Optional.of(LearnRefusal.NEEDS_SKILL);
    }
    for (final LearnCheck check : attempt.pool().checks()) {
      final Optional<LearnRefusal> refusal = check.check(attempt);
      if (refusal.isPresent()) {
        return refusal;
      }
    }
    return attempt.progress().free() < cost(attempt)
        ? Optional.of(LearnRefusal.TOO_FEW_POINTS)
        : Optional.empty();
  }

  static Optional<LearnAttempt> attempt(
      final SkillData data,
      final PlayerEntity player,
      final Identifier id,
      final int rank,
      final Function<SkillPool, PoolProgress> progress) {
    final Optional<Skill> skill = data.skill(id);
    return skill
        .flatMap(data::treeOf)
        .flatMap(tree -> SkillPool.find(tree.pool()))
        .map(
            pool ->
                new LearnAttempt(
                    player,
                    pool,
                    progress.apply(pool),
                    id,
                    skill.orElseThrow(),
                    data.branchOf(skill.orElseThrow()).orElseThrow(),
                    rank));
  }

  static PoolProgress learned(final LearnAttempt attempt) {
    final List<LearnedSkill> learned = new ArrayList<>(attempt.progress().learned());
    learned.add(new LearnedSkill(attempt.skillId(), cost(attempt)));
    return attempt.progress().withLearned(learned);
  }

  private static Optional<LearnAttempt> attempt(
      final PlayerEntity player, final Identifier skill, final int rank) {
    return attempt(
        SkillData.of(player.getWorld()),
        player,
        skill,
        rank,
        pool -> SkillProgress.get(player, pool));
  }

  private static int ownedRank(final LearnAttempt attempt) {
    return attempt.progress().rank(attempt.skillId());
  }

  private static int cost(final LearnAttempt attempt) {
    return attempt.skill().ranks().get(attempt.rank() - 1).cost();
  }
}
