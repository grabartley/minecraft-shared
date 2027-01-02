package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;

public final class GunReadiness {

  public static final int RAISE_TICKS = 3;

  private static final PerHolder<PlayerEntity, HandTiming> SEEN = new PerHolder<>();

  private GunReadiness() {}

  public static void watch(final PlayerEntity player) {
    watched(player);
  }

  private static synchronized HandTiming watched(final PlayerEntity player) {
    final int slot = player.getInventory().selectedSlot;
    final Item main = player.getMainHandStack().getItem();
    final Item off = player.getOffHandStack().getItem();
    final boolean sprinting = player.isSprinting();
    final long now = player.getWorld().getTime();
    final Optional<HandTiming> seen = SEEN.get(player);
    if (seen.isEmpty()) {
      final HandTiming fresh = new HandTiming(slot, main, off, sprinting, now);
      SEEN.put(player, fresh);
      return fresh;
    }
    seen.get().see(slot, main, off, sprinting, now);
    return seen.get();
  }

  public static boolean ready(final LivingEntity holder, final Hand hand, final GunStats stats) {
    if (!(holder instanceof PlayerEntity player)) {
      return true;
    }
    return watched(player).ready(hand, player.getWorld().getTime(), stats);
  }

  public static boolean sprintReady(final LivingEntity holder, final GunStats stats) {
    if (!(holder instanceof PlayerEntity player)) {
      return true;
    }
    return watched(player).sprintReady(player.getWorld().getTime(), stats);
  }

  public static boolean lowered(final LivingEntity holder, final GunStats stats) {
    if (!(holder instanceof PlayerEntity player)) {
      return holder.isSprinting();
    }
    return watched(player).lowered(player.getWorld().getTime(), stats, RAISE_TICKS);
  }

  public static boolean sprintedSince(final PlayerEntity player, final long tick) {
    return watched(player).sprintedSince(tick);
  }
}
