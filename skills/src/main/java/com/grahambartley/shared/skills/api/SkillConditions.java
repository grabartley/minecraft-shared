package com.grahambartley.shared.skills.api;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillConditions {

  private static final Map<Identifier, Predicate<PlayerEntity>> CONDITIONS =
      new ConcurrentHashMap<>();

  private SkillConditions() {}

  public static void register(final Identifier id, final Predicate<PlayerEntity> condition) {
    if (CONDITIONS.putIfAbsent(id, Objects.requireNonNull(condition, "condition")) != null) {
      throw new IllegalStateException("Skill condition " + id + " is already registered");
    }
  }

  public static boolean isRegistered(final Identifier id) {
    return CONDITIONS.containsKey(id);
  }

  public static boolean test(final Identifier id, final PlayerEntity player) {
    final Predicate<PlayerEntity> condition = CONDITIONS.get(id);
    return condition != null && condition.test(player);
  }
}
