package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.reload.Reloading;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class PressedClears {

  private record Clear(ItemStack gun, int used) {}

  private static final Map<Hand, PerHolder<LivingEntity, Clear>> CLEARING =
      new EnumMap<>(Map.of(Hand.MAIN_HAND, new PerHolder<>(), Hand.OFF_HAND, new PerHolder<>()));

  private PressedClears() {}

  public static void press(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final GunSpec spec) {
    final GunControls.JamPress press =
        GunControls.jamPress(HeldGuns.mayClear(holder, gun), clearing(holder, hand, gun));
    if (press == GunControls.JamPress.IGNORE) {
      return;
    }
    GunActions.dryClick(holder, hand, spec);
    if (press == GunControls.JamPress.CLEAR) {
      Reloading.attacking(holder, hand);
      CLEARING.get(hand).put(holder, new Clear(gun, 0));
    }
  }

  public static boolean clearing(final LivingEntity holder) {
    return Arrays.stream(Hand.values())
        .anyMatch(hand -> clearing(holder, hand, holder.getStackInHand(hand)));
  }

  static boolean clearing(final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return CLEARING.get(hand).get(holder).filter(clear -> clear.gun() == gun).isPresent();
  }

  public static void tick() {
    CLEARING.forEach(
        (hand, clears) -> clears.advance((holder, clear) -> next(holder, hand, clear)));
  }

  private static Optional<Clear> next(
      final LivingEntity holder, final Hand hand, final Clear clear) {
    if (holder.isAlive()
        && !holder.isRemoved()
        && holder.getStackInHand(hand) == clear.gun()
        && GunUse.clearing(holder, hand, clear.gun(), clear.used())) {
      return Optional.of(new Clear(clear.gun(), clear.used() + 1));
    }
    GunActions.end(holder, hand, GunClip.CLEAR);
    return Optional.empty();
  }
}
