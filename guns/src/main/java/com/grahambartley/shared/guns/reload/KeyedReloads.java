package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.GunItem;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class KeyedReloads {

  private static final class Keyed {
    private final Hand hand;
    private final ItemStack gun;
    private int used;

    private Keyed(final Hand hand, final ItemStack gun) {
      this.hand = hand;
      this.gun = gun;
    }
  }

  private static final Map<LivingEntity, Keyed> RELOADING =
      Collections.synchronizedMap(new WeakHashMap<>());

  private KeyedReloads() {}

  public static boolean start(final LivingEntity holder) {
    final Optional<Hand> hand = gunHand(holder);
    if (hand.isEmpty() || holder.isUsingItem() || RELOADING.containsKey(holder)) {
      return false;
    }
    final ItemStack gun = holder.getStackInHand(hand.get());
    if (!ResolvedGun.of(holder, hand.get(), gun)
            .map(resolved -> resolved.stats().flag(GunStat.KEY_RELOADS))
            .orElse(false)
        || !Reloader.canStart(holder, hand.get(), gun)) {
      return false;
    }
    RELOADING.put(holder, new Keyed(hand.get(), gun));
    return true;
  }

  public static boolean reloading(final LivingEntity holder) {
    return RELOADING.containsKey(holder);
  }

  public static void stop(final LivingEntity holder) {
    RELOADING.remove(holder);
  }

  public static void attacking(final LivingEntity holder, final Hand attackingHand) {
    final Keyed keyed = RELOADING.get(holder);
    if (keyed != null && keyed.hand != attackingHand) {
      stop(holder);
    }
  }

  public static void tick() {
    synchronized (RELOADING) {
      final Iterator<Map.Entry<LivingEntity, Keyed>> entries = RELOADING.entrySet().iterator();
      while (entries.hasNext()) {
        final Map.Entry<LivingEntity, Keyed> entry = entries.next();
        if (!advanced(entry.getKey(), entry.getValue())) {
          entries.remove();
        }
      }
    }
  }

  public static void clear() {
    RELOADING.clear();
  }

  private static boolean advanced(final LivingEntity holder, final Keyed keyed) {
    if (!holder.isAlive()
        || holder.isRemoved()
        || holder.isSprinting()
        || holder.getStackInHand(keyed.hand) != keyed.gun) {
      return false;
    }
    final boolean going = Reloader.tick(holder, keyed.hand, keyed.gun, keyed.used);
    keyed.used++;
    return going;
  }

  static Optional<Hand> gunHand(final LivingEntity holder) {
    for (final Hand hand : Hand.values()) {
      if (holder.getStackInHand(hand).getItem() instanceof GunItem) {
        return Optional.of(hand);
      }
    }
    return Optional.empty();
  }
}
