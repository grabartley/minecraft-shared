package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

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
