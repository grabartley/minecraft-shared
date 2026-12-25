package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.Triggers;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.item.GunMods;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

final class GunKit {

  static final String ARENA = "gb_test_server:gun_arena";
  static final String LANE = "gb_test_server:gun_lane";
  static final int FLIGHT_TICKS = 10;
  static final int SETTLE_TICKS = 10;
  static final int SPREAD_TICKS = 20;

  private static final Map<UUID, List<Long>> SHOTS = new ConcurrentHashMap<>();

  static {
    GunEvents.FIRED.register(
        shot -> heard(SHOTS, shot.shooter(), shot.shooter().getWorld().getTime()));
  }

  private GunKit() {}

  static ItemStack gun(final Item item, final GunState state) {
    final ItemStack gun = new ItemStack(item);
    GunComponents.set(gun, state);
    return gun;
  }

  static ItemStack muzzleLoaded(final Item item, final int charge, final Item round) {
    return gun(item, GunState.EMPTY.withCharge(charge).withChamber(new ItemStack(round)));
  }

  static ItemStack pistolWith(final Item round) {
    return gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY.withChamber(new ItemStack(round)));
  }

  static ItemStack pistolFitted(final Item mod) {
    return fitted(chambered(GunFixtures.SERVICE_PISTOL, 0), mod);
  }

  static ItemStack rounds(final int count) {
    return new ItemStack(GunFixtures.PISTOL_ROUND, count);
  }

  static ItemStack chambered(final Item item, final int inFeed) {
    return gun(
        item,
        GunState.EMPTY
            .withChamber(rounds(1))
            .withFeed(inFeed == 0 ? List.of() : List.of(rounds(inFeed))));
  }

  static ItemStack fitted(final ItemStack gun, final Item mod) {
    GunMods.fit(gun, new ItemStack(mod), GunDefinitions.server()).orElseThrow();
    return gun;
  }

  static ItemStack box(final ItemStack... held) {
    final ItemStack box = new ItemStack(GunFixtures.CARTRIDGE_BOX);
    box.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(List.of(held)));
    return box;
  }

  static int inBox(final ItemStack box, final Item item) {
    return box
        .getOrDefault(DataComponentTypes.BUNDLE_CONTENTS, BundleContentsComponent.DEFAULT)
        .stream()
        .filter(stack -> stack.isOf(item))
        .mapToInt(ItemStack::getCount)
        .sum();
  }

  static ItemStack carried(final ServerPlayerEntity player, final Item item) {
    for (int slot = 0; slot < player.getInventory().size(); slot++) {
      if (player.getInventory().getStack(slot).isOf(item)) {
        return player.getInventory().getStack(slot);
      }
    }
    return ItemStack.EMPTY;
  }

  static int bullets(final TestContext context) {
    return context
        .getWorld()
        .getEntitiesByClass(BulletEntity.class, context.getTestBox().expand(8.0), bullet -> true)
        .size();
  }

  static IronGolemEntity golem(final TestContext context, final BlockPos relative) {
    final IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, relative);
    golem.setAiDisabled(true);
    return golem;
  }

  static HuskEntity husk(final TestContext context, final BlockPos at, final float yaw) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, at);
    husk.setAiDisabled(true);
    husk.setYaw(yaw);
    husk.setHeadYaw(yaw);
    return husk;
  }

  static <T> List<T> listen(final Map<UUID, List<T>> heard, final Entity entity) {
    final List<T> events = Collections.synchronizedList(new ArrayList<>());
    heard.put(entity.getUuid(), events);
    return events;
  }

  static <T> void heard(final Map<UUID, List<T>> heard, final Entity entity, final T event) {
    final List<T> events = heard.get(entity.getUuid());
    if (events != null) {
      events.add(event);
    }
  }

  static float fire(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final ItemStack gun,
      final LivingEntity target) {
    final float before = target.getHealth();
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, target),
        GunShooting.Outcome.FIRED,
        "the outcome of a clean loaded shot");
    return before - target.getHealth();
  }

  static List<Long> shotTicks(
      final TestContext context,
      final ServerPlayerEntity player,
      final long from,
      final long until,
      final boolean pressEachTick) {
    final List<Long> shots = Collections.synchronizedList(new ArrayList<>());
    TestPlayers.beforeEachTick(
        player,
        () -> {
          final long tick = context.getTick();
          if (tick == from) {
            SHOTS.put(player.getUuid(), shots);
          }
          if (tick >= until) {
            SHOTS.remove(player.getUuid());
            return;
          }
          if (tick >= from && pressEachTick) {
            pull(player);
          }
        });
    return shots;
  }

  static void pull(final ServerPlayerEntity player) {
    Triggers.release(player);
    Triggers.pull(player);
  }

  static void press(final ServerPlayerEntity player, final Hand hand) {
    player.stopUsingItem();
    player.interactionManager.interactItem(
        player, player.getServerWorld(), player.getStackInHand(hand), hand);
  }

  static void well(final TestContext context, final BlockPos feet) {
    for (final BlockPos level : List.of(feet, feet.up())) {
      for (final Direction side : Direction.Type.HORIZONTAL) {
        context.setBlockState(level.offset(side), Blocks.GLASS);
      }
      context.setBlockState(level, Blocks.WATER);
    }
  }

  static void isolate() {
    isolate(GunOverrides.NONE);
  }

  static void isolate(final GunOverrides overrides) {
    GunDefinitions.overrides(overrides);
  }

  static GunOverrides misfiring() {
    GunOverrides misfiring =
        override(GunOverrides.NONE, GunFixtures.WHEELLOCK_PISTOL, GunStat.FAILURE_START, 100);
    misfiring = override(misfiring, GunFixtures.WHEELLOCK_PISTOL, GunStat.FAILURE_MAX, 100);
    return misfiring;
  }

  static GunOverrides override(
      final GunOverrides base, final Item gun, final GunStat stat, final double value) {
    return base.with(Registries.ITEM.getId(gun), stat, value);
  }

  static IronGolemEntity golemAt(final TestContext context, final Vec3d relative) {
    final IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, relative);
    golem.setAiDisabled(true);
    return golem;
  }

  static GunStats stats(final LivingEntity holder, final Hand hand) {
    return ResolvedGun.of(holder, hand, holder.getStackInHand(hand)).orElseThrow().stats();
  }

  static float[] dealtAtRanges(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final long start,
      final int[] ranges,
      final Supplier<ItemStack> loaded) {
    final float[] dealt = new float[ranges.length];
    for (int shot = 0; shot < ranges.length; shot++) {
      final int index = shot;
      final long firedAt = start + (long) index * FLIGHT_TICKS;
      final IronGolemEntity[] golem = new IronGolemEntity[1];
      context.runAtTick(
          firedAt,
          () -> {
            golem[0] = golem(context, new BlockPos(2, 2, 1 + ranges[index]));
            dealt[index] = golem[0].getHealth();
            fire(context, shooter, loaded.get(), golem[0]);
          });
      context.runAtTick(
          firedAt + FLIGHT_TICKS - 1,
          () -> {
            dealt[index] -= golem[0].getHealth();
            golem[0].discard();
          });
    }
    return dealt;
  }

  static GunOverrides straight(final Item gun) {
    GunOverrides straight = override(GunOverrides.NONE, gun, GunStat.AIMED_SPREAD, 0.0);
    straight = override(straight, gun, GunStat.HIP_SPREAD, 0.0);
    return override(straight, gun, GunStat.MOVING_SPREAD, 0.0);
  }

  static void checkSpread(
      final TestContext context,
      final long start,
      final ItemStack gun,
      final float hip,
      final float moving,
      final float aimed,
      final float walkingAimed) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(1, () -> player.setStackInHand(Hand.MAIN_HAND, gun));
    context.runAtEveryTick(() -> player.setOnGround(true));
    context.runAtTick(
        start,
        () -> {
          context.assertEquals(spread(player), hip, "the spread of a settled hip shot");
          step(context, player, 3);
        });
    context.runAtTick(
        start + 1,
        () -> {
          context.assertEquals(spread(player), moving, "the spread of a moving hip shot");
          Aims.want(player, true);
        });
    context.runAtTick(
        start + 1 + SETTLE_TICKS,
        () -> {
          context.assertEquals(Aims.share(player), 1.0, "the aim after settling");
          context.assertEquals(spread(player), aimed, "the spread of a settled aimed shot");
          step(context, player, 2);
        });
    context.runAtTick(
        start + 2 + SETTLE_TICKS,
        () -> {
          context.assertEquals(spread(player), walkingAimed, "the spread of a walking aimed shot");
          TestPlayers.finish(context, player);
        });
  }

  private static void step(
      final TestContext context, final ServerPlayerEntity player, final int x) {
    final BlockPos to = context.getAbsolutePos(new BlockPos(x, 2, 2));
    player.refreshPositionAndAngles(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0);
  }

  private static float spread(final ServerPlayerEntity player) {
    final ResolvedGun gun =
        ResolvedGun.of(player, Hand.MAIN_HAND, player.getMainHandStack()).orElseThrow();
    return Unsteadiness.spread(player, gun.stats(), Aims.share(player));
  }

  static void checkJamRamp(final TestContext context, final ServerPlayerEntity player) {
    final Wear wear = Wear.of(stats(player, Hand.MAIN_HAND));
    context.assertEquals(wear.failureChance(60), 0.0, "the jam chance of shot 60");
    context.assertEquals(wear.failureChance(61), 0.02, "the jam chance of shot 61");
    context.assertEquals(wear.failureChance(62), 0.03, "the jam chance of shot 62");
    context.assertEquals(wear.failureChance(74), 0.15, "the jam chance of shot 74");
    context.assertEquals(wear.failureChance(90), 0.15, "the jam chance of shot 90");
  }
}
