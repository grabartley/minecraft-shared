package com.grahambartley.shared.skills.api;

import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SkillEvents {

  @FunctionalInterface
  public interface ExperienceGained {
    void gained(ServerPlayerEntity player, SkillPool pool, double amount);
  }

  @FunctionalInterface
  public interface PointsEarned {
    void earned(ServerPlayerEntity player, SkillPool pool, int points);
  }

  @FunctionalInterface
  public interface SkillLearned {
    void learned(ServerPlayerEntity player, LearnAttempt attempt);
  }

  @FunctionalInterface
  public interface SkillsForgotten {
    void forgotten(ServerPlayerEntity player, SkillPool pool, List<LearnedSkill> ranks);
  }

  @FunctionalInterface
  public interface PowerUsed {
    void used(ServerPlayerEntity player, PowerUse use);
  }

  public static final Event<ExperienceGained> EXPERIENCE_GAINED =
      EventFactory.createArrayBacked(
          ExperienceGained.class,
          listeners ->
              (player, pool, amount) -> {
                for (final ExperienceGained listener : listeners) {
                  listener.gained(player, pool, amount);
                }
              });

  public static final Event<PointsEarned> POINTS_EARNED =
      EventFactory.createArrayBacked(
          PointsEarned.class,
          listeners ->
              (player, pool, points) -> {
                for (final PointsEarned listener : listeners) {
                  listener.earned(player, pool, points);
                }
              });

  public static final Event<SkillLearned> SKILL_LEARNED =
      EventFactory.createArrayBacked(
          SkillLearned.class,
          listeners ->
              (player, attempt) -> {
                for (final SkillLearned listener : listeners) {
                  listener.learned(player, attempt);
                }
              });

  public static final Event<SkillsForgotten> SKILLS_FORGOTTEN =
      EventFactory.createArrayBacked(
          SkillsForgotten.class,
          listeners ->
              (player, pool, ranks) -> {
                for (final SkillsForgotten listener : listeners) {
                  listener.forgotten(player, pool, ranks);
                }
              });

  public static final Event<PowerUsed> POWER_USED =
      EventFactory.createArrayBacked(
          PowerUsed.class,
          listeners ->
              (player, use) -> {
                for (final PowerUsed listener : listeners) {
                  listener.used(player, use);
                }
              });

  private SkillEvents() {}
}
