package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.bar.BarChanges;
import com.grahambartley.shared.skills.bar.BarPages;
import com.grahambartley.shared.skills.bar.PowerBars;
import com.grahambartley.shared.skills.power.LastingPowers;
import com.grahambartley.shared.skills.power.PlayerCooldowns;
import com.grahambartley.shared.skills.power.PowerCasting;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class PlayerPowers {

  private PlayerPowers() {}

  public static List<SkillPool> pages(final PlayerEntity player) {
    return BarPages.of(player);
  }

  public static PowerBar bar(final PlayerEntity player, final SkillPool pool) {
    return PowerBars.usable(player, pool);
  }

  public static Optional<PowerRefusal> place(
      final ServerPlayerEntity player,
      final SkillPool pool,
      final int slot,
      final Identifier skill) {
    return BarChanges.change(player, pool, slot, Optional.of(skill));
  }

  public static Optional<PowerRefusal> clearSlot(
      final ServerPlayerEntity player, final SkillPool pool, final int slot) {
    return BarChanges.change(player, pool, slot, Optional.empty());
  }

  public static Optional<PowerRefusal> use(
      final ServerPlayerEntity player, final Identifier skill) {
    return use(player, skill, PowerHeading.NONE);
  }

  public static Optional<PowerRefusal> use(
      final ServerPlayerEntity player, final Identifier skill, final PowerHeading heading) {
    return PowerCasting.use(player, skill, heading);
  }

  public static int cooldownTicks(final PlayerEntity player, final Identifier skill) {
    return PlayerCooldowns.ticksLeft(player, skill);
  }

  public static void startCooldown(
      final ServerPlayerEntity player, final Identifier skill, final int ticks) {
    if (ticks < 0) {
      throw new IllegalArgumentException("A cooldown must be 0 ticks or more: " + ticks);
    }
    PlayerCooldowns.start(player, skill, ticks);
  }

  public static void clearCooldowns(final ServerPlayerEntity player) {
    PlayerCooldowns.clear(player);
  }

  public static int lastingTicks(final PlayerEntity player, final Identifier skill) {
    return LastingPowers.ticksLeft(player, skill);
  }

  public static boolean isLasting(final PlayerEntity player, final Identifier skill) {
    return LastingPowers.isLasting(player, skill);
  }

  public static boolean setLastingTicks(
      final ServerPlayerEntity player, final Identifier skill, final int ticks) {
    if (ticks < 1) {
      throw new IllegalArgumentException("A power must last 1 tick or more: " + ticks);
    }
    return LastingPowers.setTicksLeft(player, skill, ticks);
  }

  public static boolean end(final ServerPlayerEntity player, final Identifier skill) {
    return LastingPowers.end(player, skill, PowerEnd.ASKED);
  }
}
