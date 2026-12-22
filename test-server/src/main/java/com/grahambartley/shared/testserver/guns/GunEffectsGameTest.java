package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class GunEffectsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int EVENT_WINDOW = 10;
  static final float NEARLY_DEAD = 3.0F;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final BlockPos WALL = new BlockPos(2, 3, 7);

  private static final Map<UUID, List<GunEvents.Shot>> SHOTS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<GunEvents.Beam>> BEAMS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<GunEvents.Light>> LIGHTS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<Entity>> SUBDUED = new ConcurrentHashMap<>();
  private static final Map<UUID, List<ItemStack>> IDLE = new ConcurrentHashMap<>();

  static {
    GunEvents.FIRED.register(shot -> add(SHOTS, shot.shooter(), shot));
    GunEvents.BEAM.register(beam -> add(BEAMS, beam.holder(), beam));
    GunEvents.LIGHT.register(light -> add(LIGHTS, light.holder(), light));
    GunEvents.SUBDUED.register((target, source) -> add(SUBDUED, target, source.getAttacker()));
    GunEvents.IDLE_INTERACT.register((player, gun) -> add(IDLE, player, gun));
  }

  private static <T> void add(final Map<UUID, List<T>> heard, final Entity entity, final T event) {
    final List<T> events = heard.get(entity.getUuid());
    if (events != null) {
      events.add(event);
    }
  }

  private static <T> List<T> listen(final Map<UUID, List<T>> heard, final Entity entity) {
    final List<T> events = Collections.synchronizedList(new ArrayList<>());
    heard.put(entity.getUuid(), events);
    return events;
  }

  private static ItemStack pistolWith(final Item round) {
    return GunKit.gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY.withChamber(new ItemStack(round)));
  }

  private static ItemStack pistolFitted(final Item mod) {
    return GunKit.fitted(GunKit.chambered(GunFixtures.SERVICE_PISTOL, 0), mod);
  }

  private static HuskEntity husk(final TestContext context, final BlockPos at, final float yaw) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, at);
    husk.setAiDisabled(true);
    husk.setYaw(yaw);
    husk.setHeadYaw(yaw);
    return husk;
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aNonLethalRoundLeavesAMobAtOneHealthAndSaysSo",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aNonLethalRoundLeavesAMobAtOneHealthAndSaysSo(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    golem.setHealth(NEARLY_DEAD);
    final List<Entity> subduedBy = listen(SUBDUED, golem);
    context.runAtTick(
        START, () -> GunKit.fire(context, shooter, pistolWith(GunFixtures.RUBBER_ROUND), golem));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(golem.isAlive(), "a non-lethal round does not kill");
          context.assertEquals(golem.getHealth(), 1.0F, "the health it leaves");
          context.assertEquals(subduedBy, List.of(shooter), "who subdued the golem");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aTracerSaysSoWhenFiredAndIsShownToOthers",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aTracerSaysSoWhenFiredAndIsShownToOthers(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = listen(SHOTS, shooter);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, pistolWith(GunFixtures.TRACER_ROUND), golem);
          GunKit.fire(context, shooter, pistolWith(GunFixtures.PISTOL_ROUND), golem);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              shots.stream().map(GunEvents.Shot::tracer).toList(),
              List.of(true, false),
              "which of the two shots was a tracer");
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertFalse(shown.isEmpty(), "the watcher is shown the tracer");
          context.assertTrue(
              golem.getBoundingBox().expand(0.1).contains(shown.getLast().ends().getLast()),
              "the tracer ends on what it hit: " + shown.getLast());
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theInteractKeySwitchesAGunLightOnAndOff",
      tickLimit = START + 2 * EVENT_WINDOW + 5)
  public void theInteractKeySwitchesAGunLightOnAndOff(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final List<GunEvents.Light> lights = listen(LIGHTS, player);
    final List<ItemStack> idle = listen(IDLE, player);
    final HuskEntity husk = husk(context, new BlockPos(3, 2, 6), 0.0F);
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
          Interactions.interact(player, InteractPayload.NOTHING);
        });
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          final BlockPos lit = WALL.north();
          context.expectBlock(GunBlocks.GUN_LIGHT, lit);
          context.assertEquals(
              context.getBlockState(lit).getLuminance(), 12, "the light in front of the wall");
          context.assertFalse(lights.isEmpty(), "the light says what it falls on");
          context.assertEquals(
              lights.getLast().block(), context.getAbsolutePos(WALL), "the block it falls on");
          context.assertEquals(lights.getLast().lit(), List.of(husk), "the creatures it lights");
          context.assertTrue(idle.isEmpty(), "switching a light is not an idle key press");
          Interactions.interact(player, InteractPayload.NOTHING);
        });
    context.runAtTick(
        START + 2 * EVENT_WINDOW,
        () -> {
          context.expectBlock(Blocks.AIR, WALL.north());
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLaserSaysWhatItLandsOnAndWhoCanSeeIt",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aLaserSaysWhatItLandsOnAndWhoCanSeeIt(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final List<GunEvents.Beam> beams = listen(BEAMS, player);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    golem.setHeadYaw(Direction.SOUTH.asRotation());
    final HuskEntity facing = husk(context, new BlockPos(5, 2, 4), Direction.WEST.asRotation());
    husk(context, new BlockPos(6, 2, 4), Direction.EAST.asRotation());
    context.runAtTick(
        START, () -> player.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.LASER_SIGHT)));
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.assertFalse(beams.isEmpty(), "the laser says where it shines");
          context.assertTrue(beams.getLast().target() == golem, "the laser lands on the golem");
          context.assertEquals(beams.getLast().watchers(), List.of(facing), "who sees the laser");
          TestPlayers.finish(context, player);
        });
  }
}
