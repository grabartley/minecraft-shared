package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class GunMuzzleGameTest implements FabricGameTest {

  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final double BELOW_THE_EYES = 0.35;
  static final int AIM_TICKS = 20;
  static final double LYING_ABOVE_THE_EYES = 0.2;
  static final double SWIMMING_EYES = 0.4;

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aStandingPlayersShotStartsInOnePlaceForEveryone",
      tickLimit = TestPlayers.READY + 5)
  public void aStandingPlayersShotStartsInOnePlaceForEveryone(final TestContext context) {
    shotStartsHigherForOthersBy(context, EntityPose.STANDING, 0.0);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aLyingPlayersShotStartsAtTheirRaisedGunForOthers",
      tickLimit = TestPlayers.READY + 5)
  public void aLyingPlayersShotStartsAtTheirRaisedGunForOthers(final TestContext context) {
    shotStartsHigherForOthersBy(
        context, EntityPose.SWIMMING, BELOW_THE_EYES + LYING_ABOVE_THE_EYES);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aLyingPlayersSingleBulletStartsAtTheirRaisedGunForOthers",
      tickLimit = TestPlayers.READY + GunKit.FLIGHT_TICKS + 5)
  public void aLyingPlayersSingleBulletStartsAtTheirRaisedGunForOthers(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final Identifier tracers = TracerPayload.ID.id();
    final ServerPlayerEntity shooter =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).declaring(tracers));
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(tracers));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shooter.setPose(EntityPose.SWIMMING);
          GunKit.fire(
              context,
              shooter,
              GunKit.gun(
                  GunFixtures.SERVICE_PISTOL,
                  GunState.EMPTY.withChamber(new ItemStack(GunFixtures.TRACER_ROUND))),
              golem);
        });
    context.runAtTick(
        TestPlayers.READY + GunKit.FLIGHT_TICKS,
        () -> {
          final double seen = firstTracer(watcher) - firstTracer(shooter);
          context.assertTrue(
              Math.abs(seen - BELOW_THE_EYES - LYING_ABOVE_THE_EYES) < 1.0E-3,
              "a watcher sees the bullet start " + seen + " blocks above where the shooter does");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  private static double firstTracer(final ServerPlayerEntity viewer) {
    return ReceivedPackets.payloads(viewer, TracerPayload.class).getFirst().from().y;
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aMobsShotStartsWhereItsBodyFacesWhateverWayItsHeadTurns",
      tickLimit = 5)
  public void aMobsShotStartsWhereItsBodyFacesWhateverWayItsHeadTurns(final TestContext context) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, SHOOTER);
    husk.setAiDisabled(true);
    husk.setYaw(Direction.SOUTH.asRotation());
    husk.setHeadYaw(Direction.WEST.asRotation());
    final Vec3d ahead =
        MuzzlePoints.ofShot(husk, Hand.MAIN_HAND).onBody().subtract(husk.getEyePos());
    context.assertTrue(
        ahead.isInRange(new Vec3d(-0.35, -BELOW_THE_EYES, Muzzle.REACH), 1.0E-3),
        "the shot starts " + ahead + " from the eyes");
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aSwimmersShotTiltsWithTheirBody",
      tickLimit = TestPlayers.READY + 5)
  public void aSwimmersShotTiltsWithTheirBody(final TestContext context) {
    GunKit.well(context, SHOOTER);
    final ServerPlayerEntity swimmer = TestPlayers.join(context, SHOOTER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          context.assertTrue(swimmer.isTouchingWater(), "the player is in the water");
          swimmer.setPose(EntityPose.SWIMMING);
          swimmer.setPitch(90.0F);
          final Vec3d down =
              MuzzlePoints.drawn(swimmer, Hand.MAIN_HAND, 1.0F)
                  .onBody()
                  .subtract(swimmer.getEyePos());
          context.assertTrue(
              Math.abs(down.y + Muzzle.REACH + SWIMMING_EYES) < 1.0E-3,
              "the shot starts " + down + " from the eyes");
          TestPlayers.finish(context, swimmer);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aMobInTheSwimmingPoseKeepsItsStandingMuzzle",
      tickLimit = 5)
  public void aMobInTheSwimmingPoseKeepsItsStandingMuzzle(final TestContext context) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, SHOOTER);
    husk.setAiDisabled(true);
    husk.setPose(EntityPose.SWIMMING);
    final double rise = MuzzlePoints.ofShot(husk, Hand.MAIN_HAND).onBody().y - husk.getEyePos().y;
    context.assertTrue(
        Math.abs(rise + BELOW_THE_EYES) < 1.0E-3, "the shot starts " + rise + " above the eyes");
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aSpectatorSeesTheShotWhereTheShooterDoes",
      tickLimit = TestPlayers.READY + 5)
  public void aSpectatorSeesTheShotWhereTheShooterDoes(final TestContext context) {
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher = TestPlayers.join(context, WATCHER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shooter.setPose(EntityPose.SWIMMING);
          final MuzzlePoints muzzle = MuzzlePoints.ofShot(shooter, Hand.MAIN_HAND);
          final double beside = muzzle.seenBy(watcher).y;
          watcher.changeGameMode(GameMode.SPECTATOR);
          watcher.setCameraEntity(shooter);
          final double through = muzzle.seenBy(watcher).y;
          context.assertTrue(
              Math.abs(beside - through - BELOW_THE_EYES - LYING_ABOVE_THE_EYES) < 1.0E-3,
              "the shot starts at " + beside + " from beside and " + through + " through the eyes");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.anAimedShotStartsInTheMiddleOfTheShootersView",
      tickLimit = TestPlayers.READY + AIM_TICKS + 5)
  public void anAimedShotStartsInTheMiddleOfTheShootersView(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher = TestPlayers.join(context, WATCHER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shooter.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 5));
          GunShooting.aim(shooter, true);
        });
    context.runAtTick(
        TestPlayers.READY + AIM_TICKS,
        () -> {
          final MuzzlePoints muzzle = MuzzlePoints.ofShot(shooter, Hand.MAIN_HAND);
          context.assertTrue(
              sideways(shooter, muzzle.seenBy(shooter)) < 1.0E-3, "the shooter sees it ahead");
          context.assertTrue(
              sideways(shooter, muzzle.seenBy(watcher)) > 0.3, "others see it at the gun hand");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  private static double sideways(final ServerPlayerEntity shooter, final Vec3d at) {
    return Math.abs(at.subtract(shooter.getEyePos()).dotProduct(Muzzle.right(shooter.getYaw())));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunMuzzleGameTest.aShotUnderALowCeilingStillLightsTheGap",
      tickLimit = TestPlayers.READY + 5)
  public void aShotUnderALowCeilingStillLightsTheGap(final TestContext context) {
    GunKit.isolate();
    for (final BlockPos ceiling : BlockPos.iterate(SHOOTER.add(-1, 1, 0), SHOOTER.add(1, 1, 2))) {
      context.setBlockState(ceiling, Blocks.STONE);
    }
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shooter.setPosition(context.getAbsolute(Vec3d.ofBottomCenter(SHOOTER)));
          shooter.setPose(EntityPose.SWIMMING);
          shooter.setPitch(-60.0F);
          GunKit.fire(
              context,
              shooter,
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND),
              golem);
          context.assertTrue(
              BlockPos.stream(SHOOTER.add(-1, 0, 0), SHOOTER.add(1, 0, 2))
                  .anyMatch(gap -> context.getBlockState(gap).isOf(GunBlocks.MUZZLE_FLASH)),
              "the muzzle flash lights the gap");
          TestPlayers.finish(context, shooter);
        });
  }

  private static void shotStartsHigherForOthersBy(
      final TestContext context, final EntityPose pose, final double higher) {
    GunKit.isolate();
    final Identifier tracers = TracerPayload.ID.id();
    final ServerPlayerEntity shooter =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).declaring(tracers));
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(tracers));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shooter.setPose(pose);
          ReceivedPackets.forget(shooter);
          ReceivedPackets.forget(watcher);
          GunKit.fire(
              context,
              shooter,
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND),
              golem);
          final double own =
              shooter.getEyeY() + shooter.getRotationVector().y * Muzzle.REACH - BELOW_THE_EYES;
          assertStartsAt(context, shooter, own, "the shooter");
          assertStartsAt(context, watcher, own + higher, "a watcher");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  private static void assertStartsAt(
      final TestContext context,
      final ServerPlayerEntity viewer,
      final double height,
      final String who) {
    final List<Double> tracers =
        ReceivedPackets.payloads(viewer, TracerPayload.class).stream()
            .map(tracer -> tracer.from().y)
            .toList();
    final List<Double> smoke =
        ReceivedPackets.ofType(viewer, ParticleS2CPacket.class).stream()
            .filter(packet -> packet.getParameters() == ParticleTypes.LARGE_SMOKE)
            .map(ParticleS2CPacket::getY)
            .toList();
    context.assertEquals(tracers.size(), 1, "the tracers sent to " + who);
    context.assertEquals(smoke.size(), 1, "the smoke sent to " + who);
    context.assertTrue(
        Math.abs(tracers.getFirst() - height) < 1.0E-3
            && Math.abs(smoke.getFirst() - height) < 1.0E-3,
        who + " sees the shot start at " + tracers + " and smoke at " + smoke + ", not " + height);
  }
}
