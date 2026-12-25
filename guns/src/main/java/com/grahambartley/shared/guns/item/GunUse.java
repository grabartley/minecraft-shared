package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.fire.TriggerPull;
import com.grahambartley.shared.guns.reload.Feeds;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public final class GunUse {

  public static final int TICKS = 72000;

  private GunUse() {}

  public static TypedActionResult<ItemStack> use(
      final World world, final PlayerEntity user, final Hand hand) {
    final ItemStack stack = user.getStackInHand(hand);
    final Optional<ResolvedGun> resolved = ResolvedGun.of(user, hand, stack);
    if (resolved.isEmpty()) {
      return TypedActionResult.pass(stack);
    }
    GunComponents.migrate(stack);
    if (hand == Hand.MAIN_HAND && HeldGuns.mainUse(user) != GunControls.MainUse.HANDLE) {
      return TypedActionResult.pass(stack);
    }
    final GunSpec spec = resolved.get().spec();
    final GunState state = GunComponents.state(stack);
    final boolean fireable = ReloadPlan.fireable(spec, state);
    if (GunControls.usePresses(spec.controls(), hand == Hand.OFF_HAND, fireable)) {
      return held(
          user,
          hand,
          stack,
          world.isClient() ? GunHolds.Hold.TRIGGER : press(user, hand, stack, resolved.get()));
    }
    if (GunControls.holdClears(spec.controls(), state.jammed()) && HeldGuns.mayClear(user, stack)) {
      return held(user, hand, stack, GunHolds.Hold.CLEAR);
    }
    if (fireable) {
      return fired(world, user, hand, stack, resolved.get());
    }
    if (Reloader.canStart(user, hand, stack)) {
      return held(
          user,
          hand,
          stack,
          KeyedReloads.reloading(user) ? GunHolds.Hold.KEYED_RELOAD : GunHolds.Hold.RELOAD);
    }
    if (!world.isClient()) {
      GunActions.dryClick(user, hand, spec);
    }
    return TypedActionResult.fail(stack);
  }

  private static GunHolds.Hold press(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final ResolvedGun resolved) {
    if (GunComponents.state(gun).jammed()) {
      PressedClears.press(holder, hand, gun, resolved.spec());
      return GunHolds.Hold.TRIGGER;
    }
    if (KeyedReloads.reloading(holder)) {
      return GunHolds.Hold.TRIGGER;
    }
    if (GunControls.emptyPress(
            DryClicks.clicked(holder, hand, gun), Reloader.canStart(holder, hand, gun))
        == GunControls.EmptyPress.CLICK) {
      DryClicks.click(holder, hand, gun, resolved.spec());
      return GunHolds.Hold.TRIGGER;
    }
    DryClicks.forget(holder, hand);
    if (!resolved.stats().flag(GunStat.KEY_RELOADS)) {
      return GunHolds.Hold.RELOAD;
    }
    KeyedReloads.start(holder, hand);
    return GunHolds.Hold.TRIGGER;
  }

  private static TypedActionResult<ItemStack> fired(
      final World world,
      final PlayerEntity user,
      final Hand hand,
      final ItemStack stack,
      final ResolvedGun resolved) {
    if (resolved.blocked()) {
      if (!world.isClient()) {
        GunActions.dryClick(user, hand, resolved.spec());
      }
      return TypedActionResult.fail(stack);
    }
    if (!GunReadiness.ready(user, hand, resolved.stats())) {
      return TypedActionResult.fail(stack);
    }
    if (world instanceof ServerWorld server) {
      DryClicks.forget(user, hand);
      TriggerPull.pull(server, user, hand, stack, resolved);
    } else {
      TriggerPull.cool(user, stack, resolved);
    }
    final FireAction action = resolved.spec().action();
    if (action == FireAction.AUTOMATIC) {
      return held(user, hand, stack, GunHolds.Hold.AUTOMATIC);
    }
    if (GunControls.holdsAfterShot(resolved.spec().controls(), resolved.spec().cycles())) {
      return held(user, hand, stack, GunHolds.Hold.TRIGGER);
    }
    return TypedActionResult.consume(stack);
  }

  private static TypedActionResult<ItemStack> held(
      final PlayerEntity user, final Hand hand, final ItemStack stack, final GunHolds.Hold hold) {
    GunHolds.hold(user, hold);
    user.setCurrentHand(hand);
    return TypedActionResult.consume(stack);
  }

  public static void tick(
      final World world, final LivingEntity user, final ItemStack stack, final int used) {
    if (!(world instanceof ServerWorld server)) {
      return;
    }
    final Hand hand = user.getActiveHand();
    final GunHolds.Hold hold = GunHolds.of(user).orElseGet(() -> inferred(stack));
    final boolean going =
        switch (hold) {
          case TRIGGER, CLEAN -> true;
          case AUTOMATIC -> automatic(server, user, hand, stack, used);
          case RELOAD -> Reloader.tick(user, hand, stack, used);
          case KEYED_RELOAD -> KeyedReloads.reloading(user);
          case CLEAR -> clearing(user, hand, stack, used);
        };
    if (!going) {
      user.stopUsingItem();
    }
    if (hold == GunHolds.Hold.RELOAD || hold == GunHolds.Hold.KEYED_RELOAD) {
      user.setSprinting(false);
    }
  }

  private static GunHolds.Hold inferred(final ItemStack stack) {
    return GunComponents.state(stack).jammed() ? GunHolds.Hold.CLEAR : GunHolds.Hold.RELOAD;
  }

  private static boolean automatic(
      final ServerWorld world,
      final LivingEntity user,
      final Hand hand,
      final ItemStack stack,
      final int used) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(user, hand, stack);
    if (waitsForPress(user, stack, resolved)) {
      return true;
    }
    final int interval = resolved.map(gun -> gun.stats().integer(GunStat.FIRE_INTERVAL)).orElse(1);
    if (used <= 0 || used % interval != 0) {
      return true;
    }
    return Shooting.fire(world, user, hand, stack, 0.0F, null) == GunShooting.Outcome.FIRED
        || waitsForPress(user, stack, resolved);
  }

  private static boolean waitsForPress(
      final LivingEntity user, final ItemStack stack, final Optional<ResolvedGun> resolved) {
    final boolean waits =
        resolved
            .filter(
                gun ->
                    GunControls.pressClears(
                        gun.spec().controls(), GunComponents.state(stack).jammed()))
            .isPresent();
    if (waits) {
      GunHolds.hold(user, GunHolds.Hold.TRIGGER);
    }
    return waits;
  }

  static boolean clearing(
      final LivingEntity user, final Hand hand, final ItemStack stack, final int used) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(user, hand, stack);
    if (resolved.isEmpty()
        || !GunComponents.state(stack).jammed()
        || !HeldGuns.mayClear(user, stack)) {
      return false;
    }
    final int clearTicks = resolved.get().stats().integer(GunStat.CLEAR_TICKS);
    if (used == 0) {
      GunActions.play(user, hand, resolved.get().spec(), GunClip.CLEAR, clearTicks);
    }
    if (used < clearTicks) {
      return true;
    }
    GunComponents.set(stack, cleared(resolved.get().spec(), GunComponents.state(stack)));
    GunNoise.play(user, resolved.get().spec().sounds().unjam());
    GunEvents.CUE.invoker().cued(user, hand, GunEvents.CLEAR);
    return false;
  }

  static GunState cleared(final GunSpec spec, final GunState state) {
    final GunState emptied = state.withJammed(false);
    return spec.cycles() ? Feeds.chamberNext(spec, emptied.withChamber(ItemStack.EMPTY)) : emptied;
  }

  public static void stopped(final World world, final LivingEntity user) {
    if (!world.isClient() && GunHolds.is(user, GunHolds.Hold.RELOAD)) {
      Reloader.ended(user);
    }
    final Hand hand = user.getActiveHand();
    if (!PressedClears.clearing(user, hand, user.getStackInHand(hand))) {
      GunActions.end(user, hand, GunClip.CLEAR);
    }
    GunHolds.release(user);
  }
}
