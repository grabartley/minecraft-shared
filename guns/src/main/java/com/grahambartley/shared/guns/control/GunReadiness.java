package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.data.GunStats;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;

public final class GunReadiness {

  private static final Map<PlayerEntity, Handling> SEEN =
      Collections.synchronizedMap(new WeakHashMap<>());

  private GunReadiness() {}

  public static void watch(final PlayerEntity player) {
    watched(player);
  }

  private static synchronized Handling watched(final PlayerEntity player) {
    final int slot = player.getInventory().selectedSlot;
    final Item main = player.getMainHandStack().getItem();
    final Item off = player.getOffHandStack().getItem();
    final boolean sprinting = player.isSprinting();
    final long now = player.getWorld().getTime();
    final Handling seen = SEEN.get(player);
    if (seen == null) {
      final Handling fresh = new Handling(slot, main, off, sprinting, now);
      SEEN.put(player, fresh);
      return fresh;
    }
    seen.see(slot, main, off, sprinting, now);
    return seen;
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

  public static float sprintRecovery(final LivingEntity holder, final GunStats stats) {
    if (!(holder instanceof PlayerEntity player)) {
      return 0.0F;
    }
    return watched(player).sprintRecovery(player.getWorld().getTime(), stats);
  }

  public static boolean sprintedSince(final PlayerEntity player, final long tick) {
    return watched(player).sprintedSince(tick);
  }

  public static void clear() {
    SEEN.clear();
  }
}
