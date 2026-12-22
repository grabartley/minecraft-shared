package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.data.FireAction;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.Bursts;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.item.GunItem;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class Triggers {

  private static final class Trigger {
    private final ItemStack gun;
    private boolean held;
    private boolean dry;
    private boolean waiting;
    private long pulledAt = Ticks.NEVER;
    private long firedAt = Ticks.NEVER;

    private Trigger(final ItemStack gun) {
      this.gun = gun;
    }
  }

  private static final Map<ServerPlayerEntity, Trigger> TRIGGERS =
      Collections.synchronizedMap(new WeakHashMap<>());

  private Triggers() {}

  public static void pull(final ServerPlayerEntity player) {
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty() || player.isSpectator()) {
      return;
    }
    final ItemStack stack = player.getMainHandStack();
    final Trigger trigger = trigger(player, stack);
    GunItem.attacking(player, Hand.MAIN_HAND);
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
    if (player.getItemCooldownManager().isCoolingDown(stack.getItem())) {
      trigger.held = true;
      return;
    }
    GunComponents.migrate(stack);
    final GunState state = GunComponents.state(stack);
    if (gun.blocked() || state.jammed()) {
      trigger.held = false;
      GunNoise.play(player, gun.spec().sounds().click());
      return;
    }
    if (!ReloadPlan.fireable(gun.spec(), state)) {
      trigger.held = false;
      if (!GunItem.reloading(player)) {
        emptyPress(player, gun, trigger);
      }
      return;
    }
    trigger.held = true;
    shoot(player, gun, trigger);
  }

  public static void release(final ServerPlayerEntity player) {
    final Trigger trigger = TRIGGERS.get(player);
    if (trigger != null) {
      trigger.held = false;
    }
  }

  public static void tick() {
    synchronized (TRIGGERS) {
      final Iterator<Map.Entry<ServerPlayerEntity, Trigger>> triggers =
          TRIGGERS.entrySet().iterator();
      while (triggers.hasNext()) {
        final Map.Entry<ServerPlayerEntity, Trigger> entry = triggers.next();
        if (!entry.getValue().held && !entry.getValue().waiting) {
          continue;
        }
        if (!held(entry.getKey(), entry.getValue())) {
          triggers.remove();
        }
      }
    }
  }

  public static void clear() {
    TRIGGERS.clear();
  }

  private static boolean held(final ServerPlayerEntity player, final Trigger trigger) {
    if (player.isRemoved() || !player.isAlive() || player.getMainHandStack() != trigger.gun) {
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
      GunNoise.play(player, gun.get().spec().sounds().click());
      trigger.held = false;
      trigger.dry = true;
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
    trigger.dry = false;
    trigger.firedAt = player.getServerWorld().getTime();
    final Gunfire.Outcome outcome =
        GunItem.shoot(player.getServerWorld(), player, Hand.MAIN_HAND, trigger.gun, gun);
    if (outcome != Gunfire.Outcome.FIRED) {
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
        GunControls.emptyPress(trigger.dry, gun.stats().flag(GunStat.KEY_RELOADS));
    if (press == GunControls.EmptyPress.RELOAD && KeyedReloads.start(player)) {
      trigger.dry = false;
      return;
    }
    GunNoise.play(player, gun.spec().sounds().click());
    trigger.dry = true;
  }

  private static Trigger trigger(final ServerPlayerEntity player, final ItemStack gun) {
    final Trigger trigger = TRIGGERS.get(player);
    if (trigger != null && trigger.gun == gun) {
      return trigger;
    }
    final Trigger fresh = new Trigger(gun);
    TRIGGERS.put(player, fresh);
    return fresh;
  }
}
