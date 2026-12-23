package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.PowerAim;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

final class HeldChoices {

  record Held(List<Optional<Object>> perEffect, long until) {

    Held {
      perEffect = List.copyOf(perEffect);
    }

    Optional<List<Optional<Object>>> at(final long now) {
      return now < until ? Optional.of(perEffect) : Optional.empty();
    }
  }

  private static final AttachmentType<Map<Identifier, Held>> TYPE =
      AttachmentRegistry.create(SkillsModule.id("power_choices"));

  private HeldChoices() {}

  static void register() {}

  static Optional<List<Optional<Object>>> of(
      final ServerPlayerEntity player, final Identifier skill) {
    return Optional.ofNullable(player.getAttachedOrElse(TYPE, Map.of()).get(skill))
        .flatMap(held -> held.at(player.getWorld().getTime()));
  }

  static List<Optional<Object>> next(
      final List<PowerAim> aims, final List<Optional<Object>> before) {
    return IntStream.range(0, aims.size())
        .mapToObj(i -> aims.get(i).choice().or(() -> before.get(i)))
        .toList();
  }

  static void tick(final ServerPlayerEntity player) {
    final long now = player.getWorld().getTime();
    player
        .getAttachedOrElse(TYPE, Map.of())
        .forEach(
            (skill, held) -> {
              if (held.at(now).isEmpty()) {
                drop(player, skill);
              }
            });
  }

  static void hold(
      final ServerPlayerEntity player,
      final Identifier skill,
      final List<Optional<Object>> choices,
      final int ticks) {
    final Map<Identifier, Held> next = new HashMap<>(player.getAttachedOrElse(TYPE, Map.of()));
    next.put(skill, new Held(choices, player.getWorld().getTime() + ticks));
    player.setAttached(TYPE, Map.copyOf(next));
  }

  static void drop(final ServerPlayerEntity player, final Identifier skill) {
    final Map<Identifier, Held> next = new HashMap<>(player.getAttachedOrElse(TYPE, Map.of()));
    if (next.remove(skill) != null) {
      player.setAttached(TYPE, next.isEmpty() ? null : Map.copyOf(next));
    }
  }
}
