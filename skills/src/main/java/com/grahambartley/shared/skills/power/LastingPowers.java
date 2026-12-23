package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.Power;
import com.grahambartley.shared.skills.api.PowerEnd;
import com.grahambartley.shared.skills.effect.ActiveSkills;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class LastingPowers {

  private static final AttachmentType<Map<Identifier, Long>> TYPE =
      AttachmentRegistry.create(
          SkillsModule.id("lasting_powers"),
          builder ->
              builder.syncWith(
                  PacketCodecs.codec(Codec.unboundedMap(Identifier.CODEC, Codec.LONG)).cast(),
                  AttachmentSyncPredicate.targetOnly()));

  private static final AttachmentType<Map<Identifier, Power>> POWERS =
      AttachmentRegistry.create(SkillsModule.id("lasting_power_data"));

  private static final AttachmentType<Boolean> COMING_BACK =
      AttachmentRegistry.create(SkillsModule.id("lasting_powers_coming_back"));

  private LastingPowers() {}

  static void register() {}

  public static boolean isLasting(final PlayerEntity player, final Identifier skill) {
    return all(player).containsKey(skill);
  }

  public static int ticksLeft(final PlayerEntity player, final Identifier skill) {
    final Long endsAt = all(player).get(skill);
    return endsAt == null
        ? 0
        : (int) Math.clamp(endsAt - player.getWorld().getTime(), 0L, Integer.MAX_VALUE);
  }

  public static boolean setTicksLeft(
      final ServerPlayerEntity player, final Identifier skill, final int ticks) {
    if (!isLasting(player, skill)) {
      return false;
    }
    endAt(player, skill, ticks);
    PowerSigns.startCue(player, skill, powers(player).get(skill), ticks);
    return true;
  }

  public static boolean end(
      final ServerPlayerEntity player, final Identifier skill, final PowerEnd why) {
    final Map<Identifier, Long> next = new HashMap<>(all(player));
    if (next.remove(skill) == null) {
      return false;
    }
    player.setAttached(TYPE, next.isEmpty() ? null : Map.copyOf(next));
    final Map<Identifier, Power> powers = new HashMap<>(powers(player));
    final Power power = powers.remove(skill);
    player.setAttached(POWERS, powers.isEmpty() ? null : Map.copyOf(powers));
    PowerSigns.endCue(player, skill, power);
    if (why != PowerEnd.LEFT && why != PowerEnd.USED_AGAIN) {
      power.endSound().ifPresent(sound -> sound.play(player));
    }
    power.effects().forEach(effect -> effect.ended(player, why));
    return true;
  }

  static void start(final ServerPlayerEntity player, final Identifier skill, final Power power) {
    final Map<Identifier, Power> powers = new HashMap<>(powers(player));
    powers.put(skill, power);
    player.setAttached(POWERS, Map.copyOf(powers));
    endAt(player, skill, power.lastTicks());
  }

  private static void endAt(
      final ServerPlayerEntity player, final Identifier skill, final int ticks) {
    final Map<Identifier, Long> next = new HashMap<>(all(player));
    next.put(skill, player.getWorld().getTime() + ticks);
    player.setAttached(TYPE, Map.copyOf(next));
  }

  static void endAll(final ServerPlayerEntity player, final PowerEnd why) {
    List.copyOf(all(player).keySet()).forEach(skill -> end(player, skill, why));
  }

  static void comeBack(final ServerPlayerEntity player) {
    player.setAttached(COMING_BACK, true);
  }

  private static void carryOver(final ServerPlayerEntity player) {
    player.removeAttached(COMING_BACK);
    powers(player)
        .values()
        .forEach(power -> power.effects().forEach(effect -> effect.carriedOver(player)));
  }

  static void tick(final ServerPlayerEntity player) {
    endDone(player);
    if (player.age > 0 && player.hasAttached(COMING_BACK)) {
      carryOver(player);
    }
  }

  private static void endDone(final ServerPlayerEntity player) {
    final Map<Identifier, Long> lasting = all(player);
    if (lasting.isEmpty()) {
      return;
    }
    final long now = player.getWorld().getTime();
    final Set<Identifier> working = ActiveSkills.of(player).keySet();
    lasting.forEach(
        (skill, endsAt) -> {
          if (endsAt <= now) {
            end(player, skill, PowerEnd.TIME);
          } else if (!working.contains(skill)) {
            end(player, skill, PowerEnd.LOST);
          }
        });
  }

  private static Map<Identifier, Long> all(final PlayerEntity player) {
    return player.getAttachedOrElse(TYPE, Map.of());
  }

  private static Map<Identifier, Power> powers(final ServerPlayerEntity player) {
    return player.getAttachedOrElse(POWERS, Map.of());
  }
}
