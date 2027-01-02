package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.Fouling;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunHolder;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.fire.Casings;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class Reloader {

  private static final PerHolder<LivingEntity, GunClip> BEGUN = new PerHolder<>();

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
    if (resolved.isEmpty() || supply.isEmpty() || !mayReload(holder, gun)) {
      return false;
    }
    final GunState state = GunComponents.state(gun);
    if (state.jammed() || Feeds.full(resolved.get().spec(), resolved.get().stats(), state)) {
      return false;
    }
    final List<ReloadStep> pass = ReloadPlan.pass(resolved.get().spec(), state);
    return !pass.isEmpty()
        && worthwhile(resolved.get().spec(), resolved.get().stats(), state, supply.get())
        && available(
            pass.getFirst(), resolved.get().spec(), resolved.get().stats(), state, supply.get());
  }

  static boolean isFull(final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return ResolvedGun.of(holder, hand, gun)
        .filter(resolved -> Feeds.full(resolved.spec(), resolved.stats(), GunComponents.state(gun)))
        .isPresent();
  }

  public static boolean mayReload(final LivingEntity holder, final ItemStack gun) {
    return GunEvents.MAY_HANDLE.invoker().mayHandle(holder, gun, GunEvents.Handling.RELOAD);
  }

  public static int stepTicks(
      final LivingEntity holder, final ItemStack gun, final GunSpec spec, final GunStats stats) {
    final GunState state = GunComponents.state(gun);
    final float seconds =
        EnchantmentHelper.getCrossbowChargeTime(
            gun, holder, ReloadPlan.seconds(totalTicks(holder, spec, stats, state)));
    return ReloadPlan.stepTicks(
        seconds,
        Wear.of(stats).reloadStretch(state.wear()),
        ReloadPlan.applicable(spec, state).size());
  }

  public static boolean tick(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final int usedTicks) {
    final boolean going = ticked(holder, hand, gun, usedTicks);
    if (!going) {
      ended(holder);
    }
    return going;
  }

  public static void ended(final LivingEntity holder) {
    BEGUN.remove(holder);
    GunNetworking.reloadStep(holder, ReloadStepPayload.ENDED);
    GunActions.end(holder, GunClip.PARTIAL_RELOAD);
    GunActions.end(holder, GunClip.EMPTY_RELOAD);
  }

  private static boolean ticked(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final int usedTicks) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(holder, hand, gun);
    final Optional<GunSupply> supply = supply(holder);
    if (resolved.isEmpty() || supply.isEmpty() || !mayReload(holder, gun)) {
      return false;
    }
    final GunSpec spec = resolved.get().spec();
    final GunStats stats = resolved.get().stats();
    final GunState held = GunComponents.state(gun);
    final List<ReloadStep> pass = ReloadPlan.pass(spec, held);
    if (pass.isEmpty() || held.jammed() || Feeds.full(spec, stats, held)) {
      return false;
    }
    final GunState state = usedTicks == 0 ? Casings.emptied(holder, hand, spec, held) : held;
    if (state != held) {
      GunComponents.set(gun, state);
    }
    if (usedTicks == 0) {
      showStep(holder, hand, gun, resolved.get(), usedTicks);
      playStarted(holder, hand, gun, resolved.get(), pass.getFirst());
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
    final boolean fouled = Fouling.of(stats, state.wear()) != Fouling.CLEAN;
    GunNoise.play(
        holder,
        step.name().equals(ReloadStep.CHARGE) ? spec.sounds().charge() : step.sound(fouled));
    final List<ReloadStep> left = ReloadPlan.pass(spec, next.get());
    if (ReloadPlan.finishes(step, state, next.get())
        || left.isEmpty()
        || Feeds.full(spec, stats, next.get())) {
      return false;
    }
    showStep(holder, hand, gun, resolved.get(), usedTicks);
    final boolean goesOn = available(left.getFirst(), spec, stats, next.get(), supply.get());
    if (goesOn) {
      BEGUN
          .get(holder)
          .ifPresent(
              reload -> playStep(holder, hand, gun, resolved.get(), left.getFirst(), reload));
    }
    GunEvents.CUE.invoker().cued(holder, hand, left.getFirst().name());
    return goesOn;
  }

  private static void playStarted(
      final LivingEntity holder,
      final Hand hand,
      final ItemStack gun,
      final ResolvedGun resolved,
      final ReloadStep first) {
    final GunClip reload = reloadClip(gun);
    BEGUN.put(holder, reload);
    if (resolved.spec().clip(first, reload).isPresent()) {
      playStep(holder, hand, gun, resolved, first, reload);
      return;
    }
    if (holder instanceof ServerPlayerEntity player) {
      final int stepTicks = stepTicks(holder, gun, resolved.spec(), resolved.stats());
      GunActions.play(
          holder, hand, resolved.spec(), reload, stepTicks * stepsLeft(player, gun, resolved));
    }
  }

  private static void playStep(
      final LivingEntity holder,
      final Hand hand,
      final ItemStack gun,
      final ResolvedGun resolved,
      final ReloadStep step,
      final GunClip reload) {
    resolved
        .spec()
        .clip(step, reload)
        .ifPresent(
            clip ->
                GunActions.play(
                    holder,
                    hand,
                    reload,
                    clip,
                    stepTicks(holder, gun, resolved.spec(), resolved.stats())));
  }

  private static GunClip reloadClip(final ItemStack gun) {
    return GunComponents.state(gun).chambered() ? GunClip.PARTIAL_RELOAD : GunClip.EMPTY_RELOAD;
  }

  private static void showStep(
      final LivingEntity holder,
      final Hand hand,
      final ItemStack gun,
      final ResolvedGun resolved,
      final int usedTicks) {
    if (!(holder instanceof ServerPlayerEntity player)) {
      return;
    }
    GunNetworking.reloadStep(
        player,
        new ReloadStepPayload(
            hand == Hand.MAIN_HAND,
            stepsLeft(player, gun, resolved),
            ReloadPlan.ticksLeft(
                usedTicks, stepTicks(holder, gun, resolved.spec(), resolved.stats()))));
  }

  static int stepsLeft(
      final ServerPlayerEntity player, final ItemStack gun, final ResolvedGun resolved) {
    final CarriedSupply supply = new CarriedSupply(player);
    return ReloadPlan.stepsLeft(
        resolved.spec(),
        resolved.stats(),
        GunComponents.state(gun),
        supply.free() ? Integer.MAX_VALUE : supply.count(rounds(resolved.spec())),
        speedloads(resolved.spec(), resolved.stats(), supply));
  }

  static Optional<GunState> step(
      final ReloadStep step,
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply) {
    if (step.name().equals(ReloadStep.CHARGE)) {
      return supply.take(charge(spec)).isPresent() || supply.free()
          ? Optional.of(state.withCharge(stats.integer(GunStat.CHARGE_SHOTS)))
          : Optional.empty();
    }
    final Optional<GunState> acted =
        switch (step.action()) {
          case NONE -> Optional.of(state);
          case SPEND_CHARGE -> Optional.of(state.withCharge(state.charge() - 1));
          case SEAT_ROUND -> round(spec, state, supply).map(state::withChamber);
          case SWAP_MAGAZINE ->
              inserted(spec, stats, state, supply, ReloadPlan.insertable(spec, stats, state));
          case CHAMBER -> Optional.of(Feeds.chamberNext(spec, state));
          case INSERT_ROUND ->
              inserted(
                  spec,
                  stats,
                  state,
                  supply,
                  speedloads(spec, stats, supply)
                      ? ReloadPlan.insertable(spec, stats, state)
                      : Math.min(1, ReloadPlan.insertable(spec, stats, state)));
        };
    return acted.map(next -> advanced(step, spec, stats, next, supply));
  }

  static boolean speedloads(final GunSpec spec, final GunStats stats, final GunSupply supply) {
    return stats.integer(GunStat.SPEEDLOADER_RELOAD_TICKS) > 0
        && spec.speedloader()
            .map(match -> supply.free() || supply.has(match::matches))
            .orElse(false);
  }

  private static int totalTicks(
      final LivingEntity holder, final GunSpec spec, final GunStats stats, final GunState state) {
    return supply(holder).filter(supply -> speedloads(spec, stats, supply)).isPresent()
        ? stats.integer(GunStat.SPEEDLOADER_RELOAD_TICKS)
        : ReloadPlan.totalTicks(stats, !state.chambered());
  }

  private static Optional<GunState> inserted(
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply,
      final int most) {
    GunState next = state;
    for (int round = 0; round < most; round++) {
      final Optional<ItemStack> taken = round(spec, next, supply);
      if (taken.isEmpty()) {
        break;
      }
      next = Feeds.pushed(spec, next, taken.get());
    }
    return next == state && !passes(spec, stats, state) ? Optional.empty() : Optional.of(next);
  }

  private static boolean passes(final GunSpec spec, final GunStats stats, final GunState state) {
    return ReloadPlan.insertable(spec, stats, state) == 0 || ReloadPlan.racks(spec, state);
  }

  static GunState advanced(
      final ReloadStep step,
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply) {
    if (step.action() == StepAction.INSERT_ROUND
        && ReloadPlan.insertable(spec, stats, state) > 0
        && (supply.has(rounds(spec)) || supply.free())) {
      return state;
    }
    final int done = state.progress() + 1;
    return state.withProgress(done >= ReloadPlan.applicable(spec, state).size() ? 0 : done);
  }

  static boolean available(
      final ReloadStep step,
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final GunSupply supply) {
    if (supply.free()) {
      return true;
    }
    if (step.name().equals(ReloadStep.CHARGE)) {
      return supply.has(charge(spec));
    }
    return switch (step.action()) {
      case SEAT_ROUND -> supply.has(rounds(spec));
      case INSERT_ROUND, SWAP_MAGAZINE -> passes(spec, stats, state) || supply.has(rounds(spec));
      case NONE, SPEND_CHARGE, CHAMBER -> true;
    };
  }

  static boolean worthwhile(
      final GunSpec spec, final GunStats stats, final GunState state, final GunSupply supply) {
    final boolean supplied = supply.free() || supply.has(rounds(spec));
    if (!spec.cycles()) {
      return state.chambered() || supplied;
    }
    return ReloadPlan.racks(spec, state)
        || ReloadPlan.insertable(spec, stats, state) > 0 && supplied;
  }

  private static Predicate<ItemStack> rounds(final GunSpec spec) {
    return spec.ammo()::matches;
  }

  private static Predicate<ItemStack> charge(final GunSpec spec) {
    return stack -> spec.charge().map(match -> match.matches(stack)).orElse(false);
  }

  static Optional<ItemStack> round(
      final GunSpec spec, final GunState state, final GunSupply supply) {
    final Predicate<ItemStack> fits = rounds(spec);
    return supply
        .take(stack -> stack.isOf(state.type().getItem()) && fits.test(stack))
        .or(() -> supply.take(fits))
        .or(() -> supply.free() ? freeRound(spec, state) : Optional.empty());
  }

  private static Optional<ItemStack> freeRound(final GunSpec spec, final GunState state) {
    return rounds(spec).test(state.type())
        ? Optional.of(state.type().copy())
        : spec.ammo().first().map(ItemStack::new);
  }
}
