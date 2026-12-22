package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.FireAction;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.data.WaterRule;
import com.grahambartley.shared.guns.fire.Bursts;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.reload.Charging;
import com.grahambartley.shared.guns.reload.Feeds;
import com.grahambartley.shared.guns.reload.HandLoading;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class GunItem extends RangedWeaponItem {

  public static final int USE_TICKS = 72000;

  private final Identifier gun;

  public GunItem(final Identifier gun, final Settings settings) {
    super(settings);
    this.gun = gun;
  }

  public Identifier gun() {
    return gun;
  }

  public Optional<GunSpec> spec(final World world) {
    return GunDefinitions.gun(world, gun);
  }

  public static boolean reloading(final LivingEntity holder) {
    return KeyedReloads.reloading(holder)
        || holder.isUsingItem()
            && holder.getActiveItem().getItem() instanceof GunItem
            && GunHolds.is(holder, GunHolds.Hold.RELOAD);
  }

  public static void stopReloading(final LivingEntity holder) {
    KeyedReloads.stop(holder);
    if (reloading(holder)) {
      holder.stopUsingItem();
    }
  }

  public static void attacking(final LivingEntity holder, final Hand attackingHand) {
    KeyedReloads.attacking(holder, attackingHand);
    if (ReloadPlan.pausedBy(
        holder.isUsingItem() && GunHolds.is(holder, GunHolds.Hold.RELOAD),
        holder.getActiveHand() != attackingHand)) {
      holder.stopUsingItem();
    }
  }

  @Override
  public Predicate<ItemStack> getProjectiles() {
    final Optional<GunSpec> spec = GunDefinitions.server().gun(gun);
    return stack -> spec.map(found -> found.ammo().matches(stack)).orElse(false);
  }

  @Override
  public int getRange() {
    return GunDefinitions.server()
        .gun(gun)
        .map(spec -> spec.stats().integer(GunStat.TRUE_RANGE))
        .orElse((int) GunStat.TRUE_RANGE.defaultValue());
  }

  @Override
  public TypedActionResult<ItemStack> use(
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
    if (state.jammed()) {
      return held(user, hand, stack, GunHolds.Hold.CLEAR);
    }
    if (ReloadPlan.fireable(spec, state)) {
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
      GunNoise.play(user, spec.sounds().click());
    }
    return TypedActionResult.fail(stack);
  }

  private TypedActionResult<ItemStack> fired(
      final World world,
      final PlayerEntity user,
      final Hand hand,
      final ItemStack stack,
      final ResolvedGun resolved) {
    if (resolved.blocked()) {
      if (!world.isClient()) {
        GunNoise.play(user, resolved.spec().sounds().click());
      }
      return TypedActionResult.fail(stack);
    }
    if (!GunReadiness.ready(user, hand, resolved.stats())) {
      return TypedActionResult.fail(stack);
    }
    if (world instanceof ServerWorld server) {
      shoot(server, user, hand, stack, resolved);
    } else {
      cool(user, stack, resolved);
    }
    final FireAction action = resolved.spec().action();
    if (action == FireAction.AUTOMATIC) {
      return held(user, hand, stack, GunHolds.Hold.AUTOMATIC);
    }
    if (resolved.spec().cycles()) {
      return held(user, hand, stack, GunHolds.Hold.TRIGGER);
    }
    return TypedActionResult.consume(stack);
  }

  public static Gunfire.Outcome shoot(
      final ServerWorld world,
      final PlayerEntity user,
      final Hand hand,
      final ItemStack stack,
      final ResolvedGun resolved) {
    final Gunfire.Outcome outcome = Gunfire.fire(world, user, hand, stack, 0.0F, null);
    if (outcome == Gunfire.Outcome.FIRED) {
      Bursts.start(
          world,
          user,
          hand,
          stack,
          shots(resolved) - 1,
          resolved.stats().integer(GunStat.BURST_GAP));
    }
    cool(user, stack, resolved);
    return outcome;
  }

  private static void cool(
      final PlayerEntity user, final ItemStack stack, final ResolvedGun resolved) {
    final GunStats stats = resolved.stats();
    user.getItemCooldownManager()
        .set(
            stack.getItem(),
            (shots(resolved) - 1) * stats.integer(GunStat.BURST_GAP)
                + stats.integer(GunStat.FIRE_INTERVAL));
  }

  private static int shots(final ResolvedGun resolved) {
    return resolved.spec().action() == FireAction.BURST
        ? resolved.stats().integer(GunStat.BURST_SHOTS)
        : 1;
  }

  private static TypedActionResult<ItemStack> held(
      final PlayerEntity user, final Hand hand, final ItemStack stack, final GunHolds.Hold hold) {
    GunHolds.hold(user, hold);
    user.setCurrentHand(hand);
    return TypedActionResult.consume(stack);
  }

  @Override
  public boolean canRepair(final ItemStack stack, final ItemStack ingredient) {
    return GunDefinitions.server()
        .gun(gun)
        .or(() -> GunDefinitions.client().gun(gun))
        .map(spec -> spec.repairedBy(ingredient))
        .orElse(false);
  }

  @Override
  public boolean canMine(
      final BlockState state, final World world, final BlockPos pos, final PlayerEntity miner) {
    return false;
  }

  @Override
  public int getMaxUseTime(final ItemStack stack, final LivingEntity user) {
    return USE_TICKS;
  }

  @Override
  public UseAction getUseAction(final ItemStack stack) {
    return UseAction.NONE;
  }

  @Override
  public void usageTick(
      final World world, final LivingEntity user, final ItemStack stack, final int remaining) {
    if (!(world instanceof ServerWorld server)) {
      return;
    }
    final int used = getMaxUseTime(stack, user) - remaining;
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
    final int interval =
        ResolvedGun.of(user, hand, stack)
            .map(resolved -> resolved.stats().integer(GunStat.FIRE_INTERVAL))
            .orElse(1);
    if (used <= 0 || used % interval != 0) {
      return true;
    }
    return Gunfire.fire(world, user, hand, stack, 0.0F, null) == Gunfire.Outcome.FIRED;
  }

  private static boolean clearing(
      final LivingEntity user, final Hand hand, final ItemStack stack, final int used) {
    final Optional<ResolvedGun> resolved = ResolvedGun.of(user, hand, stack);
    if (resolved.isEmpty() || !GunComponents.state(stack).jammed()) {
      return false;
    }
    if (used < resolved.get().stats().integer(GunStat.CLEAR_TICKS)) {
      return true;
    }
    GunComponents.set(stack, cleared(resolved.get().spec(), GunComponents.state(stack)));
    GunNoise.play(user, resolved.get().spec().sounds().unjam());
    GunEvents.CUE.invoker().cued(user, hand, GunEvents.CLEAR);
    return false;
  }

  public static GunState cleared(final GunSpec spec, final GunState state) {
    final GunState emptied = state.withJammed(false);
    return spec.cycles() ? Feeds.chamberNext(spec, emptied.withChamber(ItemStack.EMPTY)) : emptied;
  }

  @Override
  public void onStoppedUsing(
      final ItemStack stack, final World world, final LivingEntity user, final int remaining) {
    if (!world.isClient() && GunHolds.is(user, GunHolds.Hold.RELOAD)) {
      GunNetworking.reloadStep(user, ReloadStepPayload.ENDED);
    }
    GunHolds.release(user);
  }

  @Override
  public void inventoryTick(
      final ItemStack stack,
      final World world,
      final Entity entity,
      final int slot,
      final boolean selected) {
    if (!(entity instanceof LivingEntity holder)) {
      return;
    }
    if (world instanceof ServerWorld) {
      GunComponents.migrate(stack);
      final Optional<GunSpec> spec = spec(world);
      if (spec.isPresent() && holder.isSubmergedInWater()) {
        soak(stack, spec.get());
      }
    }
    for (final Hand hand : Hand.values()) {
      if (holder.getStackInHand(hand) == stack) {
        ResolvedGun.of(holder, hand, stack)
            .ifPresent(resolved -> Unsteadiness.watch(holder, resolved.stats()));
      }
    }
  }

  static void soak(final ItemStack stack, final GunSpec spec) {
    final GunState state = GunComponents.state(stack);
    if (spec.water() == WaterRule.LOSE_ROUND && state.chambered()) {
      GunComponents.set(stack, state.withChamber(ItemStack.EMPTY).withProgress(0));
    } else if (spec.water() == WaterRule.JAM && !state.soaked()) {
      GunComponents.set(stack, state.withSoaked(true));
    }
  }

  @Override
  public boolean onClicked(
      final ItemStack stack,
      final ItemStack cursor,
      final Slot slot,
      final ClickType click,
      final PlayerEntity player,
      final StackReference cursorReference) {
    if (cursor.isEmpty() || !slot.canTakePartial(player)) {
      return false;
    }
    if (click == ClickType.RIGHT
        && (Charging.fill(player, stack, cursor) || HandLoading.fill(player, stack, cursor))) {
      return true;
    }
    return ModDrops.drop(player, stack, cursor, cursorReference);
  }

  @Override
  public void appendTooltip(
      final ItemStack stack,
      final TooltipContext context,
      final List<Text> tooltip,
      final TooltipType type) {
    final GunData data = shownData();
    final GunState state = GunComponents.state(stack);
    data.gun(gun)
        .ifPresent(
            spec ->
                tooltip.addAll(
                    GunTooltip.lines(
                        spec,
                        spec.stats().apply(ResolvedGun.changes(data, spec, state, false)),
                        state)));
  }

  private GunData shownData() {
    return GunDefinitions.client().gun(gun).isPresent()
        ? GunDefinitions.client()
        : GunDefinitions.server();
  }

  @Override
  protected void shoot(
      final LivingEntity shooter,
      final ProjectileEntity projectile,
      final int index,
      final float speed,
      final float divergence,
      final float yaw,
      @Nullable final LivingEntity target) {
    projectile.setVelocity(
        shooter, shooter.getPitch(), shooter.getYaw() + yaw, 0.0F, speed, divergence);
  }
}
