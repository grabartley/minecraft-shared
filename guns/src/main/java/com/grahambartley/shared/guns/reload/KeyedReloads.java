package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import java.util.Arrays;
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
    if (holder.isUsingItem() || RELOADING.containsKey(holder)) {
      return false;
    }
    final Optional<Keyed> keyed =
        Arrays.stream(Hand.values()).flatMap(hand -> keyed(holder, hand).stream()).findFirst();
    keyed.ifPresent(started -> RELOADING.put(holder, started));
    return keyed.isPresent();
  }

  private static Optional<Keyed> keyed(final LivingEntity holder, final Hand hand) {
    final ItemStack gun = holder.getStackInHand(hand);
    return reloadsByKey(holder, hand, gun) && Reloader.canStart(holder, hand, gun)
        ? Optional.of(new Keyed(hand, gun))
        : Optional.empty();
  }

  private static boolean reloadsByKey(
      final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return ResolvedGun.of(holder, hand, gun)
        .map(resolved -> resolved.stats().flag(GunStat.KEY_RELOADS))
        .orElse(false);
  }

  public static boolean reloading(final LivingEntity holder) {
    return RELOADING.containsKey(holder);
  }

  public static void stop(final LivingEntity holder) {
    if (RELOADING.remove(holder) != null) {
      GunNetworking.reloadStep(holder, ReloadStepPayload.ENDED);
    }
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
        final Optional<Keyed> next = next(entry.getKey(), entry.getValue());
        if (next.isEmpty()) {
          entries.remove();
        } else {
          entry.setValue(next.get());
        }
      }
    }
  }

  public static void clear() {
    RELOADING.clear();
  }

  private static Optional<Keyed> next(final LivingEntity holder, final Keyed keyed) {
    if (!holder.isAlive()
        || holder.isRemoved()
        || holder.isSprinting()
        || holder.getStackInHand(keyed.hand) != keyed.gun) {
      GunNetworking.reloadStep(holder, ReloadStepPayload.ENDED);
      return Optional.empty();
    }
    final boolean going = Reloader.tick(holder, keyed.hand, keyed.gun, keyed.used);
    keyed.used++;
    if (going) {
      return Optional.of(keyed);
    }
    return keyed.hand == Hand.MAIN_HAND ? keyed(holder, Hand.OFF_HAND) : Optional.empty();
  }
}
