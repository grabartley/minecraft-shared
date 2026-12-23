package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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

public final class GunMuzzleGameTest implements FabricGameTest {

  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final double BELOW_THE_EYES = 0.35;
  static final double LYING_ABOVE_THE_EYES = 0.2;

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
