package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;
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

  private static final PerHolder<LivingEntity, Keyed> RELOADING = new PerHolder<>();

  private KeyedReloads() {}

  public static boolean start(final LivingEntity holder) {
    return start(holder, Arrays.stream(Hand.values()));
  }

  public static boolean start(final LivingEntity holder, final Hand hand) {
    return start(holder, Stream.of(hand));
  }

  private static boolean start(final LivingEntity holder, final Stream<Hand> hands) {
    if (holder.isUsingItem() || RELOADING.get(holder).isPresent()) {
      return false;
    }
    final Optional<Keyed> keyed = hands.flatMap(hand -> keyed(holder, hand).stream()).findFirst();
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

  public static boolean hasRoom(final LivingEntity holder) {
    return Arrays.stream(Hand.values())
        .anyMatch(
            hand -> {
              final ItemStack gun = holder.getStackInHand(hand);
              return reloadsByKey(holder, hand, gun) && !Reloader.isFull(holder, hand, gun);
            });
  }

  public static boolean reloading(final LivingEntity holder) {
    return RELOADING.get(holder).isPresent();
  }

  public static void stop(final LivingEntity holder) {
    if (RELOADING.remove(holder).isPresent()) {
      Reloader.ended(holder);
    }
  }

  public static void attacking(final LivingEntity holder, final Hand attackingHand) {
    if (RELOADING.get(holder).filter(keyed -> keyed.hand != attackingHand).isPresent()) {
      stop(holder);
    }
  }

  public static void tick() {
    RELOADING.advance(KeyedReloads::next);
  }

  private static Optional<Keyed> next(final LivingEntity holder, final Keyed keyed) {
    if (!holder.isAlive()
        || holder.isRemoved()
        || holder.isSprinting()
        || holder.getStackInHand(keyed.hand) != keyed.gun) {
      Reloader.ended(holder);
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
