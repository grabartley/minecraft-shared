package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunLight;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.effect.Beam;
import com.grahambartley.shared.guns.effect.GunLights;
import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.ServerTickManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.border.WorldBorder;

public final class GunEffectsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int EVENT_WINDOW = 10;
  static final float NEARLY_DEAD = 3.0F;
  static final int TOO_HUNGRY_TO_HEAL = 10;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final BlockPos WALL = new BlockPos(2, 3, 7);
  static final BlockPos LIT = WALL.north();
  static final int LIGHT_CHECK = 20;
  static final int WATER_TICKS = 5;
  static final int MUSKETOON_PELLETS = 10;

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

  private static ServerPlayerEntity lightWall(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
          GunLight.turn(player, Hand.MAIN_HAND, true);
        });
    return player;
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
      batchId = "GunEffectsGameTest.theShotThatBreaksASuppressedGunIsStillSuppressed",
      tickLimit = START + 5)
  public void theShotThatBreaksASuppressedGunIsStillSuppressed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = listen(SHOTS, shooter);
    final ItemStack gun = pistolFitted(GunFixtures.SUPPRESSOR);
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
    final List<GunEvents.Shot> shots = listen(SHOTS, shooter);
    final ItemStack gun = pistolFitted(GunFixtures.SUPPRESSOR);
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
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.assertEquals(
              context.getBlockState(LIT).getLuminance(), 12, "the light in front of the wall");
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
          context.expectBlock(Blocks.AIR, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLaserStartsWhereABuriedBarrelGoesIntoTheFloor",
      tickLimit = 20)
  public void aLaserStartsWhereABuriedBarrelGoesIntoTheFloor(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    final Beam beam = Beam.blocks(husk, Hand.MAIN_HAND, 16.0, 1.0F);
    final Vec3d raised = husk.getPos().add(0.0, 1.0, 0.5);
    context.assertEquals(beam.leaving(husk, raised), raised, "the start of a clear barrel");
    final Vec3d start = beam.leaving(husk, husk.getPos().add(0.0, -0.3, 0.5));
    context.assertTrue(
        start.isInRange(new Vec3d(husk.getX(), husk.getY(), start.getZ()), 0.05)
            && start.getZ() > husk.getZ()
            && start.getZ() < husk.getZ() + 0.5,
        "a barrel under the floor starts its beam on the floor, not at " + start);
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLaserPassesACornerBesideAClearBarrel",
      tickLimit = 20)
  public void aLaserPassesACornerBesideAClearBarrel(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    final Vec3d eye = husk.getCameraPosVec(1.0F);
    final BlockPos beside = SHOOTER.up().west();
    context.setBlockState(beside, Blocks.STONE);
    final Beam beam = Beam.blocks(husk, Hand.MAIN_HAND, 16.0, 1.0F);
    final Vec3d barrel = eye.add(-0.9, 0.0, 0.55);
    final BlockHitResult between =
        context
            .getWorld()
            .raycast(
                new RaycastContext(
                    eye,
                    barrel,
                    RaycastContext.ShapeType.VISUAL,
                    RaycastContext.FluidHandling.NONE,
                    husk));
    context.assertEquals(
        between.getBlockPos(),
        context.getAbsolutePos(beside),
        "the corner between the eye and the gun");
    context.assertEquals(beam.leaving(husk, barrel), barrel, "the start past a corner");
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLaserStartsAboveAThinBlockItsBarrelGoesThrough",
      tickLimit = 20)
  public void aLaserStartsAboveAThinBlockItsBarrelGoesThrough(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    for (final BlockPos hatch : List.of(SHOOTER.south(), SHOOTER.south(2))) {
      context.setBlockState(
          hatch, Blocks.OAK_TRAPDOOR.getDefaultState().with(TrapdoorBlock.HALF, BlockHalf.TOP));
    }
    final Vec3d eye = husk.getCameraPosVec(1.0F);
    for (final double ahead : List.of(5.0, 64.0)) {
      final Vec3d start = aimed(husk, eye, ahead).leaving(husk, husk.getPos().add(0.0, 0.6, 1.1));
      context.assertTrue(
          Math.abs(start.getY() - husk.getY() - 1.0 - Beam.OFF_THE_SURFACE) < 1.0E-6
              && start.getZ() > husk.getZ() + 0.5
              && start.getZ() < husk.getZ() + 1.1,
          "a barrel through a trapdoor starts its beam on top of it, not at " + start);
    }
    context.complete();
  }

  private static Beam aimed(final HuskEntity husk, final Vec3d eye, final double ahead) {
    return new Beam(
        eye, MuzzlePoints.drawn(husk, Hand.MAIN_HAND, 1.0F), eye.add(0.0, 0.0, ahead), null, husk);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLaserNeverStartsPastWhatItLandsOn",
      tickLimit = 20)
  public void aLaserNeverStartsPastWhatItLandsOn(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    final Vec3d eye = husk.getCameraPosVec(1.0F);
    final Vec3d past = eye.add(-0.4, -0.2, 0.8);
    context.assertTrue(
        aimed(husk, eye, 0.4).leaving(husk, past).isInRange(eye.add(-0.19, -0.095, 0.38), 1E-6),
        "a barrel past the target starts its beam just short of the target");
    context.assertEquals(
        aimed(husk, eye, 0.0).leaving(husk, past), eye, "the start inside the target");
    context.complete();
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
          GunKit.fire(context, shooter, pistolWith(GunFixtures.RUBBER_ROUND), target);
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
      batchId = "GunEffectsGameTest.aMobLightsTheWallWithItsGun",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aMobLightsTheWallWithItsGun(final TestContext context) {
    GunKit.isolate();
    final HuskEntity guard = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          guard.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
          GunLight.turn(guard, Hand.MAIN_HAND, true);
        });
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          guard.discard();
        });
    context.addInstantFinalTask(() -> context.expectBlock(Blocks.AIR, LIT));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aLightLeftWithNobodyHoldingItGoesOut",
      tickLimit = LIGHT_CHECK + 5)
  public void aLightLeftWithNobodyHoldingItGoesOut(final TestContext context) {
    context.setBlockState(LIT, GunBlocks.GUN_LIGHT);
    context
        .getWorld()
        .scheduleBlockTick(context.getAbsolutePos(LIT), GunBlocks.GUN_LIGHT, LIGHT_CHECK);
    context.runAtTick(
        LIGHT_CHECK + 2,
        () -> {
          context.expectBlock(Blocks.AIR, LIT);
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aGunLightInWaterLeavesTheWaterThere",
      tickLimit = START + 2 * EVENT_WINDOW + 5)
  public void aGunLightInWaterLeavesTheWaterThere(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    for (final Direction side : List.of(Direction.EAST, Direction.WEST, Direction.DOWN)) {
      context.setBlockState(LIT.offset(side), Blocks.GLASS);
    }
    context.setBlockState(LIT.north(), Blocks.WATER);
    context.setBlockState(LIT, Blocks.WATER);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.assertTrue(
              context.getBlockState(LIT).getFluidState().isStill(), "the lit water is still water");
          GunLight.turn(player, Hand.MAIN_HAND, false);
        });
    context.runAtTick(
        START + 2 * EVENT_WINDOW,
        () -> {
          context.expectBlock(Blocks.WATER, LIT);
          context.assertTrue(
              context.getBlockState(LIT).getFluidState().isStill(), "the water is a source again");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aBucketTakesTheWaterFromALitSpot",
      tickLimit = 20)
  public void aBucketTakesTheWaterFromALitSpot(final TestContext context) {
    final BlockPos at = context.getAbsolutePos(LIT);
    context.setBlockState(
        LIT, GunBlocks.GUN_LIGHT.getDefaultState().with(Properties.WATERLOGGED, true));
    final ItemStack filled =
        ((FluidDrainable) GunBlocks.GUN_LIGHT)
            .tryDrainFluid(null, context.getWorld(), at, context.getBlockState(LIT));
    context.assertTrue(filled.isOf(Items.WATER_BUCKET), "the bucket is filled");
    context.assertTrue(
        context.getBlockState(LIT).getFluidState().isEmpty(), "no water is left in the lit spot");
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aPortalCanBeLitThroughAGunLight",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aPortalCanBeLitThroughAGunLight(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    for (final BlockPos pos : BlockPos.iterate(LIT.add(-1, -1, 0), LIT.add(2, 3, 0))) {
      context.setBlockState(pos, Blocks.OBSIDIAN);
    }
    for (final BlockPos pos : BlockPos.iterate(LIT, LIT.add(1, 2, 0))) {
      context.setBlockState(pos, Blocks.AIR);
    }
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.setBlockState(LIT.east(), Blocks.FIRE);
          context.expectBlock(Blocks.NETHER_PORTAL, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theInteractKeySwitchesALightInTheOffHand",
      tickLimit = START + 5)
  public void theInteractKeySwitchesALightInTheOffHand(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.OFF_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
          Interactions.interact(player, InteractPayload.NOTHING);
          context.assertTrue(GunLight.on(player, Hand.OFF_HAND), "the light is switched on");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theInteractKeySwitchesALightOnABlockThePlayerMayNotTouch",
      tickLimit = START + 5)
  public void theInteractKeySwitchesALightOnABlockThePlayerMayNotTouch(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    final BlockPos lever = SHOOTER.up().south();
    context.setBlockState(lever.south(), Blocks.STONE);
    context.setBlockState(
        lever, Blocks.LEVER.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
          final BlockPos at = context.getAbsolutePos(lever);
          final WorldBorder border = context.getWorld().getWorldBorder();
          final double size = border.getSize();
          border.setSize(1.0);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(at.toCenterPos(), Direction.NORTH, at, false),
                  InteractPayload.NOT_PREDICTED));
          border.setSize(size);
          context.assertFalse(
              context.getBlockState(lever).get(Properties.POWERED), "the lever stays as it was");
          context.assertTrue(GunLight.on(player, Hand.MAIN_HAND), "the light is switched on");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aMobsLightStaysOnWhileTicksAreFrozen",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aMobsLightStaysOnWhileTicksAreFrozen(final TestContext context) {
    GunKit.isolate();
    final HuskEntity guard = husk(context, SHOOTER, Direction.SOUTH.asRotation());
    guard.setStackInHand(Hand.MAIN_HAND, pistolFitted(GunFixtures.FLASHLIGHT));
    GunLight.turn(guard, Hand.MAIN_HAND, true);
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          final ServerTickManager ticks = context.getWorld().getServer().getTickManager();
          ticks.setFrozen(true);
          ticks.step();
          GunLights.settle();
          GunLights.settle();
          ticks.setFrozen(false);
          ticks.step();
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.complete();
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
          final ItemStack gun = pistolWith(GunFixtures.TRACER_ROUND);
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

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.waterFlowsThroughALitSpot",
      tickLimit = START + EVENT_WINDOW + 3 * WATER_TICKS + 5)
  public void waterFlowsThroughALitSpot(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    final BlockPos source = LIT.east();
    context.setBlockState(LIT.down(), Blocks.GLASS);
    for (final Direction side : Direction.values()) {
      if (side != Direction.UP && side != Direction.WEST) {
        context.setBlockState(source.offset(side), Blocks.GLASS);
      }
    }
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.setBlockState(source, Blocks.WATER);
        });
    context.runAtTick(
        START + EVENT_WINDOW + 3 * WATER_TICKS,
        () -> {
          context.expectBlock(Blocks.WATER, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.fireCanBeLitWhereAGunLightFalls",
      tickLimit = START + EVENT_WINDOW + 5)
  public void fireCanBeLitWhereAGunLightFalls(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    context.setBlockState(LIT.down(), Blocks.STONE);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.useStackOnBlock(
              player, new ItemStack(Items.FLINT_AND_STEEL), LIT.down(2), Direction.UP);
          context.expectBlock(Blocks.FIRE, LIT);
          TestPlayers.finish(context, player);
        });
  }
}
