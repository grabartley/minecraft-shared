package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.TripwireBlock;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class GunEffectsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final float NEARLY_DEAD = 3.0F;
  static final int TOO_HUNGRY_TO_HEAL = 10;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final BlockPos WALL = new BlockPos(2, 3, 7);
  static final int SLOW_FLIGHT_TICKS = 20;
  static final int MUSKETOON_PELLETS = 10;

  private static final Map<UUID, List<GunEvents.Shot>> SHOTS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<Entity>> SUBDUED = new ConcurrentHashMap<>();

  private static final Map<UUID, List<GunEvents.BlockHit>> BLOCK_HITS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<GunEvents.Tracer>> TRACERS = new ConcurrentHashMap<>();

  static {
    GunEvents.BLOCK_HIT.register(hit -> GunKit.heard(BLOCK_HITS, hit.shooter(), hit));
    GunEvents.TRACER.register(tracer -> GunKit.heard(TRACERS, tracer.shooter(), tracer));
    GunEvents.FIRED.register(shot -> GunKit.heard(SHOTS, shot.shooter(), shot));
    GunEvents.SUBDUED.register(
        (target, source) -> GunKit.heard(SUBDUED, target, source.getAttacker()));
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
    final List<Entity> subduedBy = GunKit.listen(SUBDUED, golem);
    context.runAtTick(
        START,
        () -> GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.RUBBER_ROUND), golem));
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
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.TRACER_ROUND), golem);
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.PISTOL_ROUND), golem);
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
      batchId = "GunEffectsGameTest.theShotThatBreaksASuppressedGunIsStillSuppressed",
      tickLimit = START + 5)
  public void theShotThatBreaksASuppressedGunIsStillSuppressed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    final ItemStack gun = GunKit.pistolFitted(GunFixtures.SUPPRESSOR);
    gun.setDamage(gun.getMaxDamage() - 1);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, gun, golem);
          context.assertTrue(shooter.getMainHandStack().isEmpty(), "the shot breaks the gun");
          context.assertEquals(
              shots.stream().map(shot -> shot.stats().flag(GunStat.SUPPRESSED)).toList(),
              List.of(true),
              "whether the shot was suppressed");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theShotThatWearsOutASuppressorIsStillSuppressed",
      tickLimit = START + 5)
  public void theShotThatWearsOutASuppressorIsStillSuppressed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    final ItemStack gun = GunKit.pistolFitted(GunFixtures.SUPPRESSOR);
    final ItemStack suppressor = new ItemStack(GunFixtures.SUPPRESSOR);
    suppressor.setDamage(suppressor.getMaxDamage() - 1);
    GunComponents.set(gun, GunComponents.state(gun).withMods(Map.of("muzzle", suppressor)));
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, gun, golem);
          context.assertTrue(
              GunComponents.state(gun).mods().get("muzzle").isOf(GunFixtures.WORN_SUPPRESSOR),
              "the shot wears the suppressor out");
          context.assertEquals(
              shots.stream().map(shot -> shot.stats().flag(GunStat.SUPPRESSED)).toList(),
              List.of(true),
              "whether the shot was suppressed");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aNonLethalRoundLeavesAPlayerTheirTotem",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aNonLethalRoundLeavesAPlayerTheirTotem(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity target =
        TestPlayers.join(context, TestPlayerSpec.at(TARGET).withoutJoinProtection());
    context.runAtTick(
        START,
        () -> {
          context.getWorld().getServer().setPvpEnabled(true);
          target.setHealth(NEARLY_DEAD);
          target.getHungerManager().setFoodLevel(TOO_HUNGRY_TO_HEAL);
          target.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.RUBBER_ROUND), target);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.getWorld().getServer().setPvpEnabled(false);
          context.assertEquals(target.getHealth(), 1.0F, "the health it leaves");
          context.assertTrue(
              target.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING), "the totem is not spent");
          TestPlayers.finish(context, shooter, target);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aVolleyOfTracersDrawsEveryPellet",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aVolleyOfTracersDrawsEveryPellet(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    context.runAtTick(
        START,
        () ->
            GunKit.fire(
                context,
                shooter,
                GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND),
                golem));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertEquals(shown.size(), 1, "the tracers sent for one volley");
          context.assertEquals(
              shown.getFirst().ends().size(), MUSKETOON_PELLETS, "the paths it draws");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aPiercingRoundFliesThroughACreatureAndStopsAtTheWall",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aPiercingRoundFliesThroughACreatureAndStopsAtTheWall(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, new BlockPos(2, 2, 3));
    for (final BlockPos wall : List.of(WALL, WALL.down())) {
      context.setBlockState(wall.north(2), Blocks.GLASS);
      context.setBlockState(wall, Blocks.STONE);
    }
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = GunKit.pistolWith(GunFixtures.TRACER_ROUND);
          gun.addEnchantment(
              context
                  .getWorld()
                  .getRegistryManager()
                  .get(RegistryKeys.ENCHANTMENT)
                  .entryOf(Enchantments.PIERCING),
              1);
          GunKit.fire(context, shooter, gun, golem);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertTrue(
              golem.getHealth() < golem.getMaxHealth(), "the round hits the creature");
          context.assertTrue(
              shown.stream().allMatch(line -> line.ends().getFirst().z > line.from().z),
              "every part of the tracer runs away from the shooter: " + shown);
          context.assertEquals(
              shown.getLast().ends().getFirst().z,
              (double) context.getAbsolutePos(WALL).getZ(),
              "where the tracer ends");
          for (final Block passed : List.of(Blocks.GLASS, Blocks.STONE)) {
            context.assertTrue(
                ReceivedPackets.ofType(watcher, ParticleS2CPacket.class).stream()
                    .anyMatch(
                        packet ->
                            packet.getParameters() instanceof BlockStateParticleEffect chips
                                && chips.getBlockState().isOf(passed)),
                "the round chips " + passed);
          }
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aVolleyOfTracersAtAWallIsDrawnForwards",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aVolleyOfTracersAtAWallIsDrawnForwards(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    context.setBlockState(SHOOTER.up().south(), Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND);
          shooter.setStackInHand(Hand.MAIN_HAND, gun);
          Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final TracerPayload shown =
              ReceivedPackets.payloads(watcher, TracerPayload.class).getFirst();
          context.assertTrue(
              shown.ends().stream().allMatch(end -> end.z > shown.from().z),
              "every line runs from the gun to the wall: " + shown);
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  private static void glassBeforeStone(final TestContext context) {
    for (final BlockPos wall : List.of(WALL, WALL.down())) {
      for (int side = -1; side <= 1; side++) {
        context.setBlockState(wall.north(2).east(side), Blocks.GLASS);
        context.setBlockState(wall.east(side), Blocks.STONE);
      }
    }
  }

  private static void lookAtWall(final TestContext context, final ServerPlayerEntity shooter) {
    shooter.lookAt(
        EntityAnchorArgumentType.EntityAnchor.EYES, context.getAbsolutePos(WALL).toCenterPos());
  }

  private static List<Block> stoppedOn(
      final TestContext context, final List<GunEvents.BlockHit> stopped) {
    return stopped.stream()
        .map(hit -> context.getWorld().getBlockState(hit.hit().getBlockPos()).getBlock())
        .toList();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aTracerTellsItsPathAndTheBlockItStopsOn",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aTracerTellsItsPathAndTheBlockItStopsOn(final TestContext context) {
    GunKit.isolate(slow(2.0));
    glassBeforeStone(context);
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final List<GunEvents.BlockHit> stopped = GunKit.listen(BLOCK_HITS, shooter);
    final List<GunEvents.Tracer> flown = GunKit.listen(TRACERS, shooter);
    context.runAtTick(
        START,
        () -> {
          lookAtWall(context, shooter);
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.TRACER_ROUND));
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              stoppedOn(context, stopped), List.of(Blocks.STONE), "what the bullet stopped on");
          context.assertTrue(
              stopped.getFirst().round().isOf(GunFixtures.TRACER_ROUND), "the round it was");
          context.assertTrue(flown.size() > 1, "the tracer flies for more than one tick");
          near(context, flown.getFirst().from(), muzzle(shooter), "where the path starts");
          near(context, stopped.getFirst().from(), muzzle(shooter), "where the shot left");
          for (int stretch = 1; stretch < flown.size(); stretch++) {
            context.assertEquals(
                flown.get(stretch).from(),
                flown.get(stretch - 1).to(),
                "each stretch starts where the last one ended");
          }
          context.assertEquals(
              flown.getLast().to(), stopped.getFirst().hit().getPos(), "where the path ends");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.everyPelletOfAVolleyTellsItsPathAndItsBlock",
      tickLimit = START + 5)
  public void everyPelletOfAVolleyTellsItsPathAndItsBlock(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunKit.straight(GunFixtures.MUSKETOON), GunFixtures.MUSKETOON, GunStat.CONE, 0.0));
    glassBeforeStone(context);
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final List<GunEvents.BlockHit> stopped = GunKit.listen(BLOCK_HITS, shooter);
    final List<GunEvents.Tracer> flown = GunKit.listen(TRACERS, shooter);
    context.runAtTick(
        START,
        () -> {
          lookAtWall(context, shooter);
          GunKit.fire(
              context,
              shooter,
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND));
          context.assertEquals(
              stoppedOn(context, stopped),
              Collections.nCopies(MUSKETOON_PELLETS, Blocks.STONE),
              "what each pellet stopped on");
          context.assertEquals(
              flown.stream().map(GunEvents.Tracer::to).toList(),
              stopped.stream().map(hit -> hit.hit().getPos()).toList(),
              "where each path ends");
          context.assertTrue(
              flown.stream().allMatch(tracer -> tracer.from().equals(shooter.getEyePos())),
              "every path starts at the shooter's eye");
          TestPlayers.finish(context, shooter);
        });
  }

  private static GunOverrides slow(final double speed) {
    return GunKit.override(
        GunKit.override(
            GunKit.straight(GunFixtures.SERVICE_PISTOL),
            GunFixtures.SERVICE_PISTOL,
            GunStat.GRAVITY,
            0.0),
        GunFixtures.SERVICE_PISTOL,
        GunStat.SPEED,
        speed);
  }

  private static Vec3d muzzle(final ServerPlayerEntity shooter) {
    return shooter.getEyePos().subtract(0.0, 0.1, 0.0);
  }

  private static void near(
      final TestContext context, final Vec3d actual, final Vec3d expected, final String what) {
    context.assertTrue(
        actual.distanceTo(expected) < 1.0E-6, what + ": " + actual + ", expected " + expected);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aBulletStopsNoBlockPastItsRange",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aBulletStopsNoBlockPastItsRange(final TestContext context) {
    final double range = 5.0;
    GunOverrides shortRange =
        GunKit.override(
            GunKit.straight(GunFixtures.SERVICE_PISTOL),
            GunFixtures.SERVICE_PISTOL,
            GunStat.TRUE_RANGE,
            range - 1.0);
    shortRange =
        GunKit.override(shortRange, GunFixtures.SERVICE_PISTOL, GunStat.SPENT_RANGE, range);
    shortRange =
        GunKit.override(shortRange, GunFixtures.SERVICE_PISTOL, GunStat.SPEED, range + 2.0);
    GunKit.isolate(shortRange);
    glassBeforeStone(context);
    context.setBlockState(WALL.south(), Blocks.TRIPWIRE);
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final List<GunEvents.BlockHit> stopped = GunKit.listen(BLOCK_HITS, shooter);
    final List<GunEvents.Tracer> flown = GunKit.listen(TRACERS, shooter);
    context.runAtTick(
        START,
        () -> {
          lookAtWall(context, shooter);
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.TRACER_ROUND));
        });
    context.runAtTick(
        START + 3, () -> context.expectBlockProperty(WALL.south(), TripwireBlock.POWERED, false));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(stopped, List.of(), "the blocks hit past the range");
          context.assertTrue(
              Math.abs(flown.getLast().to().distanceTo(muzzle(shooter)) - range) < 1.0E-6,
              "the path ends where the bullet is spent");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aBlockPlacedOverABulletStopsIt",
      tickLimit = START + SLOW_FLIGHT_TICKS + 5)
  public void aBlockPlacedOverABulletStopsIt(final TestContext context) {
    placedOverABullet(context, Blocks.IRON_BLOCK, Blocks.IRON_BLOCK);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aBulletFliesOnThroughGlassPlacedOverIt",
      tickLimit = START + SLOW_FLIGHT_TICKS + 5)
  public void aBulletFliesOnThroughGlassPlacedOverIt(final TestContext context) {
    placedOverABullet(context, Blocks.GLASS, Blocks.STONE);
  }

  private static void placedOverABullet(
      final TestContext context, final Block placed, final Block stopsOn) {
    GunKit.isolate(slow(0.5));
    context.setBlockState(WALL, Blocks.STONE);
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final List<GunEvents.BlockHit> stopped = GunKit.listen(BLOCK_HITS, shooter);
    final List<GunEvents.Tracer> flown = GunKit.listen(TRACERS, shooter);
    context.runAtTick(
        START,
        () -> {
          lookAtWall(context, shooter);
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.TRACER_ROUND));
        });
    context.runAtTick(
        START + 5,
        () ->
            context
                .getWorld()
                .setBlockState(BlockPos.ofFloored(flown.getLast().to()), placed.getDefaultState()));
    context.runAtTick(
        START + SLOW_FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              stoppedOn(context, stopped), List.of(stopsOn), "what the bullet stopped on");
          context.assertEquals(GunKit.bullets(context), 0, "the bullets still in the air");
          context.assertTrue(
              flown.stream().noneMatch(tracer -> tracer.from().equals(tracer.to())),
              "every stretch goes somewhere");
          TestPlayers.finish(context, shooter);
        });
  }
}
