package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.fire.Bursts;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.fire.TriggerPull;
import com.grahambartley.shared.guns.item.DryClicks;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.item.PressedClears;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloading;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class Triggers {

  private static final class Trigger {
    private final ItemStack gun;
    private boolean held;
    private boolean waiting;
    private long pulledAt = Ticks.NEVER;
    private long firedAt = Ticks.NEVER;

    private Trigger(final ItemStack gun) {
      this.gun = gun;
    }
  }

  private static final PerHolder<ServerPlayerEntity, Trigger> TRIGGERS = new PerHolder<>();

  private Triggers() {}

  public static void pull(final ServerPlayerEntity player) {
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty() || player.isSpectator()) {
      return;
    }
    final ItemStack stack = player.getMainHandStack();
    final Trigger trigger = trigger(player, stack);
    Reloading.attacking(player, Hand.MAIN_HAND);
    trigger.pulledAt = player.getServerWorld().getTime();
    if (!GunReadiness.ready(player, Hand.MAIN_HAND, gun.get().stats())) {
      trigger.held = true;
      trigger.waiting = true;
      return;
    }
    press(player, gun.get(), trigger, stack);
  }

  private static void press(
      final ServerPlayerEntity player,
      final ResolvedGun gun,
      final Trigger trigger,
      final ItemStack stack) {
    GunComponents.migrate(stack);
    final GunState state = GunComponents.state(stack);
    if (GunControls.pressClears(gun.spec().controls(), state.jammed())) {
      trigger.held = false;
      PressedClears.press(player, Hand.MAIN_HAND, stack, gun.spec());
      return;
    }
    if (player.getItemCooldownManager().isCoolingDown(stack.getItem())) {
      trigger.held = true;
      return;
    }
    if (gun.blocked() || state.jammed()) {
      trigger.held = false;
      GunActions.dryClick(player, Hand.MAIN_HAND, gun.spec());
      return;
    }
    if (!ReloadPlan.fireable(gun.spec(), state)) {
      trigger.held = false;
      if (!Reloading.reloading(player)) {
        emptyPress(player, gun, trigger);
      }
      return;
    }
    trigger.held = true;
    shoot(player, gun, trigger);
  }

  public static void release(final ServerPlayerEntity player) {
    TRIGGERS.get(player).ifPresent(trigger -> trigger.held = false);
  }

  public static void tick() {
    TRIGGERS.keepIf(
        (player, trigger) -> !trigger.held && !trigger.waiting || held(player, trigger));
  }

  private static boolean held(final ServerPlayerEntity player, final Trigger trigger) {
    if (player.isRemoved() || !player.isAlive() || player.getMainHandStack() != trigger.gun) {
      DryClicks.forget(player, Hand.MAIN_HAND);
      return false;
    }
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty()) {
      trigger.held = false;
      trigger.waiting = false;
      return true;
    }
    if (trigger.waiting) {
      return waited(player, gun.get(), trigger);
    }
    if (gun.get().spec().action() != FireAction.AUTOMATIC) {
      trigger.held = false;
      return true;
    }
    if (cooling(player, gun.get(), trigger)
        || !GunReadiness.ready(player, Hand.MAIN_HAND, gun.get().stats())) {
      return true;
    }
    if (!ReloadPlan.fireable(gun.get().spec(), GunComponents.state(trigger.gun))) {
      DryClicks.click(player, Hand.MAIN_HAND, trigger.gun, gun.get().spec());
      trigger.held = false;
      return true;
    }
    shoot(player, gun.get(), trigger);
    return true;
  }

  private static boolean waited(
      final ServerPlayerEntity player, final ResolvedGun gun, final Trigger trigger) {
    if (GunReadiness.sprintedSince(player, trigger.pulledAt)) {
      trigger.waiting = false;
      trigger.held = false;
      return true;
    }
    if (!GunReadiness.ready(player, Hand.MAIN_HAND, gun.stats())) {
      return true;
    }
    trigger.waiting = false;
    final boolean held = trigger.held;
    press(player, gun, trigger, trigger.gun);
    trigger.held = held && trigger.held;
    return true;
  }

  private static void shoot(
      final ServerPlayerEntity player, final ResolvedGun gun, final Trigger trigger) {
    DryClicks.forget(player, Hand.MAIN_HAND);
    trigger.firedAt = player.getServerWorld().getTime();
    final GunShooting.Outcome outcome =
        TriggerPull.pull(player.getServerWorld(), player, Hand.MAIN_HAND, trigger.gun, gun);
    if (outcome != GunShooting.Outcome.FIRED) {
      trigger.held = false;
    }
  }

  private static boolean cooling(
      final ServerPlayerEntity player, final ResolvedGun gun, final Trigger trigger) {
    if (trigger.firedAt == Ticks.NEVER) {
      return player.getItemCooldownManager().isCoolingDown(trigger.gun.getItem());
    }
    return !Bursts.due(
        player.getServerWorld().getTime(),
        trigger.firedAt,
        gun.stats().integer(GunStat.FIRE_INTERVAL));
  }

  private static void emptyPress(
      final ServerPlayerEntity player, final ResolvedGun gun, final Trigger trigger) {
    final GunControls.EmptyPress press =
        GunControls.emptyPress(
            DryClicks.clicked(player, Hand.MAIN_HAND, trigger.gun),
            gun.stats().flag(GunStat.KEY_RELOADS));
    if (press == GunControls.EmptyPress.RELOAD && KeyedReloads.start(player)) {
      DryClicks.forget(player, Hand.MAIN_HAND);
      return;
    }
    DryClicks.click(player, Hand.MAIN_HAND, trigger.gun, gun.spec());
  }

  private static Trigger trigger(final ServerPlayerEntity player, final ItemStack gun) {
    final Optional<Trigger> trigger = TRIGGERS.get(player);
    if (trigger.isPresent() && trigger.get().gun == gun) {
      return trigger.get();
    }
    DryClicks.forget(player, Hand.MAIN_HAND);
    final Trigger fresh = new Trigger(gun);
    TRIGGERS.put(player, fresh);
    return fresh;
  }
}
