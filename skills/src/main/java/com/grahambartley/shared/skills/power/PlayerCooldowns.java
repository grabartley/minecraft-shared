package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class PlayerCooldowns {

  static final Codec<Map<Identifier, Cooldown>> CODEC =
      Codec.unboundedMap(Identifier.CODEC, Cooldown.CODEC);

  private static final AttachmentType<Map<Identifier, Cooldown>> TYPE =
      AttachmentRegistry.create(
          SkillsModule.id("power_cooldowns"),
          builder ->
              builder
                  .persistent(CODEC)
                  .copyOnDeath()
                  .syncWith(
                      PacketCodecs.codec(CODEC).cast(), AttachmentSyncPredicate.targetOnly()));

  private PlayerCooldowns() {}

  public static void register() {}

  public static Optional<Cooldown> of(final PlayerEntity player, final Identifier skill) {
    return Optional.ofNullable(all(player).get(skill));
  }

  public static int ticksLeft(final PlayerEntity player, final Identifier skill) {
    final long now = player.getWorld().getTime();
    return of(player, skill).map(cooldown -> cooldown.ticksLeft(now)).orElse(0);
  }

  public static void start(
      final ServerPlayerEntity player, final Identifier skill, final int ticks) {
    final long now = player.getWorld().getTime();
    save(player, started(all(player), Map.of(skill, new Cooldown(now + ticks, ticks)), now));
  }

  public static void adopt(final ServerPlayerEntity player, final Map<Identifier, Long> readyAt) {
    final long now = player.getWorld().getTime();
    save(player, adopted(all(player), readyAt, now));
  }

  public static void clear(final ServerPlayerEntity player) {
    save(player, Map.of());
  }

  static Map<Identifier, Cooldown> started(
      final Map<Identifier, Cooldown> running,
      final Map<Identifier, Cooldown> added,
      final long now) {
    final Map<Identifier, Cooldown> next = new HashMap<>(running);
    next.putAll(added);
    next.values().removeIf(cooldown -> cooldown.ticksLeft(now) == 0);
    return Map.copyOf(next);
  }

  static Map<Identifier, Cooldown> adopted(
      final Map<Identifier, Cooldown> running,
      final Map<Identifier, Long> readyAt,
      final long now) {
    final Map<Identifier, Cooldown> old = new HashMap<>();
    readyAt.forEach(
        (skill, ready) -> {
          final Cooldown cooldown =
              new Cooldown(ready, (int) Math.clamp(ready - now, 0L, Integer.MAX_VALUE));
          final Cooldown current = running.get(skill);
          if (current == null || current.readyAt() < ready) {
            old.put(skill, cooldown);
          }
        });
    return started(running, old, now);
  }

  private static Map<Identifier, Cooldown> all(final PlayerEntity player) {
    return player.getAttachedOrElse(TYPE, Map.of());
  }

  private static void save(
      final ServerPlayerEntity player, final Map<Identifier, Cooldown> cooldowns) {
    if (!cooldowns.equals(all(player))) {
      player.setAttached(TYPE, cooldowns.isEmpty() ? null : cooldowns);
    }
  }
}
