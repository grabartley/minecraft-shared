package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunHolder;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.MagazineItem;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class Reloader {

  private Reloader() {}

  public static Optional<GunSupply> supply(final LivingEntity holder) {
    if (holder instanceof PlayerEntity player) {
      return Optional.of(new CarriedSupply(player));
    }
    return holder instanceof GunHolder gunHolder
        ? Optional.of(gunHolder.gunSupply())
        : Optional.empty();
  }

  public static boolean canStart(final LivingEntity holder, final Hand hand, final ItemStack gun) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(holder, hand, gun);
    final Optional<GunSupply> supply = supply(holder);
    if (resolved.isEmpty() || supply.isEmpty()) {
      return false;
    }
    final GunState state = GunComponents.state(gun);
    if (state.jammed() || Feeds.full(resolved.get().spec(), resolved.get().stats(), state)) {
      return false;
    }
    final List<ReloadStep> pass = ReloadPlan.pass(resolved.get().spec(), state);
    return !pass.isEmpty()
        && available(pass.getFirst(), resolved.get().spec(), state, supply.get());
  }

  public static int stepTicks(
      final LivingEntity holder, final ItemStack gun, final GunSpec spec, final GunStats stats) {
    final GunState state = GunComponents.state(gun);
    final float seconds =
        EnchantmentHelper.getCrossbowChargeTime(
            gun, holder, ReloadPlan.seconds(ReloadPlan.totalTicks(stats, !state.chambered())));
    return ReloadPlan.stepTicks(
        seconds,
        Wear.of(stats).reloadStretch(state.wear()),
        ReloadPlan.applicable(spec, state).size());
  }

  public static boolean tick(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final int usedTicks) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(holder, hand, gun);
    final Optional<GunSupply> supply = supply(holder);
    if (resolved.isEmpty() || supply.isEmpty()) {
      return false;
    }
    final GunSpec spec = resolved.get().spec();
    final GunStats stats = resolved.get().stats();
    final GunState state = GunComponents.state(gun);
    final List<ReloadStep> pass = ReloadPlan.pass(spec, state);
    if (pass.isEmpty() || state.jammed() || Feeds.full(spec, stats, state)) {
      return false;
    }
    if (usedTicks == 0) {
      GunEvents.CUE.invoker().cued(holder, hand, pass.getFirst().name());
    }
    if (!ReloadPlan.stepEnds(usedTicks, stepTicks(holder, gun, spec, stats))) {
      return true;
    }
    final ReloadStep step = pass.getFirst();
    final Optional<GunState> next = step(step, spec, stats, state, supply.get());
    if (next.isEmpty()) {
      GunNoise.play(holder, spec.sounds().click());
      return false;
    }
    GunComponents.set(gun, next.get());
    final boolean fouled = Wear.of(stats).stage(state.wear()) != Wear.Stage.CLEAN;
    GunNoise.play(
        holder,
        step.name().equals(ReloadStep.CHARGE) ? spec.sounds().charge() : step.sound(fouled));
    final List<ReloadStep> left = ReloadPlan.pass(spec, next.get());
    if (ReloadPlan.finishes(step, state, next.get())
        || left.isEmpty()
        || Feeds.full(spec, stats, next.get())) {
      return false;
    }
    GunEvents.CUE.invoker().cued(holder, hand, left.getFirst().name());
    return available(left.getFirst(), spec, next.get(), supply.get());
  }

  static Optional<GunState> step(
      final ReloadStep step,
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply) {
    if (step.name().equals(ReloadStep.CHARGE)) {
      return take(supply, charge(spec), spec.charge())
          .map(unused -> state.withCharge(stats.integer(GunStat.CHARGE_SHOTS)));
    }
    final Optional<GunState> acted =
        switch (step.action()) {
          case NONE -> Optional.of(state);
          case SPEND_CHARGE -> Optional.of(state.withCharge(state.charge() - 1));
          case SEAT_ROUND ->
              take(supply, rounds(spec), Optional.of(spec.ammo())).map(state::withChamber);
          case SWAP_MAGAZINE -> swapped(spec, state, supply);
          case CHAMBER -> Optional.of(Feeds.chamberNext(spec, state));
          case INSERT_ROUND ->
              take(supply, rounds(spec), Optional.of(spec.ammo()))
                  .map(round -> state.withFeed(Stacks.pushed(state.feed(), round)));
        };
    return acted.map(next -> advanced(step, spec, stats, next, supply));
  }

  static GunState advanced(
      final ReloadStep step,
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply) {
    if (step.action() == StepAction.INSERT_ROUND
        && ReloadPlan.room(stats, state) > 0
        && (supply.has(rounds(spec)) || supply.free())) {
      return state;
    }
    final int done = state.progress() + 1;
    return state.withProgress(done >= ReloadPlan.applicable(spec, state).size() ? 0 : done);
  }

  static boolean available(
      final ReloadStep step, final GunSpec spec, final GunState state, final GunSupply supply) {
    if (supply.free()) {
      return true;
    }
    if (step.name().equals(ReloadStep.CHARGE)) {
      return supply.has(charge(spec));
    }
    return switch (step.action()) {
      case SEAT_ROUND, INSERT_ROUND -> supply.has(rounds(spec));
      case SWAP_MAGAZINE -> supply.has(fuller(spec, state));
      case NONE, SPEND_CHARGE, CHAMBER -> true;
    };
  }

  private static Optional<GunState> swapped(
      final GunSpec spec, final GunState state, final GunSupply supply) {
    final Optional<ItemStack> magazine =
        supply.takeFullest(fuller(spec, state), Feeds::magazineRounds);
    final Optional<ItemStack> inserted =
        magazine.or(() -> supply.free() ? freeMagazine(spec) : Optional.empty());
    if (inserted.isEmpty()) {
      return Optional.empty();
    }
    supply.give(state.magazine());
    return Optional.of(state.withMagazine(inserted.get()));
  }

  private static Predicate<ItemStack> fuller(final GunSpec spec, final GunState state) {
    final int current = Feeds.magazineRounds(state.magazine());
    return stack ->
        spec.magazines().map(match -> match.matches(stack)).orElse(false)
            && Feeds.magazineRounds(stack) > current;
  }

  private static Predicate<ItemStack> rounds(final GunSpec spec) {
    return spec.ammo()::matches;
  }

  private static Predicate<ItemStack> charge(final GunSpec spec) {
    return stack -> spec.charge().map(match -> match.matches(stack)).orElse(false);
  }

  private static Optional<ItemStack> take(
      final GunSupply supply,
      final Predicate<ItemStack> wanted,
      final Optional<ItemMatch> freebie) {
    final Optional<ItemStack> taken = supply.take(wanted);
    if (taken.isPresent() || !supply.free()) {
      return taken;
    }
    return freebie.flatMap(ItemMatch::first).map(ItemStack::new);
  }

  static Optional<ItemStack> freeMagazine(final GunSpec spec) {
    return spec.magazines()
        .flatMap(ItemMatch::first)
        .map(ItemStack::new)
        .map(
            magazine -> {
              spec.ammo()
                  .first()
                  .ifPresent(
                      round ->
                          MagazineItem.fill(
                              magazine,
                              new ItemStack(round, MagazineItem.capacity(magazine)),
                              MagazineItem.capacity(magazine)));
              return magazine;
            });
  }
}
