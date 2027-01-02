package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.effect.Beam;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class GunLasersGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int EVENT_WINDOW = 10;
  static final int SPRINT_TO_FIRE_TICKS = 20;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);

  private static final Map<UUID, List<GunEvents.Beam>> BEAMS = new ConcurrentHashMap<>();

  static {
    GunEvents.BEAM.register(beam -> GunKit.heard(BEAMS, beam.holder(), beam));
  }

  private static Beam aimed(final HuskEntity husk, final Vec3d eye, final double ahead) {
    return new Beam(
        eye, MuzzlePoints.drawn(husk, Hand.MAIN_HAND, 1.0F), eye.add(0.0, 0.0, ahead), null, husk);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLasersGameTest.aLaserStartsWhereABuriedBarrelGoesIntoTheFloor",
      tickLimit = 20)
  public void aLaserStartsWhereABuriedBarrelGoesIntoTheFloor(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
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
      batchId = "GunLasersGameTest.aLaserPassesACornerBesideAClearBarrel",
      tickLimit = 20)
  public void aLaserPassesACornerBesideAClearBarrel(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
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
      batchId = "GunLasersGameTest.aLaserStartsAboveAThinBlockItsBarrelGoesThrough",
      tickLimit = 20)
  public void aLaserStartsAboveAThinBlockItsBarrelGoesThrough(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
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

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLasersGameTest.aLaserNeverStartsPastWhatItLandsOn",
      tickLimit = 20)
  public void aLaserNeverStartsPastWhatItLandsOn(final TestContext context) {
    GunKit.isolate();
    final HuskEntity husk = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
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
      batchId = "GunLasersGameTest.aLaserSaysWhatItLandsOnAndWhoCanSeeIt",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aLaserSaysWhatItLandsOnAndWhoCanSeeIt(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final List<GunEvents.Beam> beams = GunKit.listen(BEAMS, player);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    golem.setHeadYaw(Direction.SOUTH.asRotation());
    final HuskEntity facing =
        GunKit.husk(context, new BlockPos(5, 2, 4), Direction.WEST.asRotation());
    GunKit.husk(context, new BlockPos(6, 2, 4), Direction.EAST.asRotation());
    context.runAtTick(
        START,
        () -> player.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.LASER_SIGHT)));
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
      batchId = "GunLasersGameTest.aLaserStaysHiddenUntilTheGunIsRaisedAfterASprint",
      tickLimit = START + 3 * SPRINT_TO_FIRE_TICKS)
  public void aLaserStaysHiddenUntilTheGunIsRaisedAfterASprint(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunOverrides.NONE,
            GunFixtures.SERVICE_PISTOL,
            GunStat.SPRINT_TO_FIRE_TICKS,
            SPRINT_TO_FIRE_TICKS));
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final List<GunEvents.Beam> beams = GunKit.listen(BEAMS, player);
    context.runAtTick(
        START,
        () -> {
          player.setSprinting(true);
          player.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.LASER_SIGHT));
        });
    context.runAtTick(START + EVENT_WINDOW, () -> player.setSprinting(false));
    context.runAtTick(
        START + 2 * EVENT_WINDOW,
        () -> context.assertTrue(beams.isEmpty(), "no laser from a gun that is still lowered"));
    context.runAtTick(
        START + 2 * EVENT_WINDOW + SPRINT_TO_FIRE_TICKS,
        () -> {
          context.assertFalse(beams.isEmpty(), "the laser is back with the gun up");
          TestPlayers.finish(context, player);
        });
  }
}
