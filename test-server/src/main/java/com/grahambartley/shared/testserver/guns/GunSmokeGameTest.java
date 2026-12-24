package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.OwnSmokePayload;
import com.grahambartley.shared.guns.network.WispPayload;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class GunSmokeGameTest implements FabricGameTest {

  private static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  private static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  private static final List<ParticleEffect> SPARKS_AND_SMOKE =
      List.of(ParticleTypes.LAVA, ParticleTypes.LARGE_SMOKE, ParticleTypes.POOF);

  private static ServerPlayerEntity join(final TestContext context, final BlockPos at) {
    return TestPlayers.join(
        context,
        TestPlayerSpec.at(at)
            .facing(Direction.SOUTH)
            .declaring(WispPayload.ID.id(), OwnSmokePayload.ID.id()));
  }

  private static ItemStack pistol() {
    return GunKit.chambered(GunFixtures.SERVICE_PISTOL, 0);
  }

  private static void shoot(
      final TestContext context, final ServerPlayerEntity shooter, final ItemStack gun) {
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null),
        GunShooting.Outcome.FIRED,
        "the outcome of a clean loaded shot");
  }

  private static List<ParticleEffect> ownSmoke(final ServerPlayerEntity player) {
    return ReceivedPackets.payloads(player, OwnSmokePayload.class).stream()
        .<ParticleEffect>map(payload -> payload.particles().getParameters())
        .toList();
  }

  private static List<ParticleEffect> particles(final ServerPlayerEntity player) {
    return ReceivedPackets.ofType(player, ParticleS2CPacket.class).stream()
        .<ParticleEffect>map(ParticleS2CPacket::getParameters)
        .filter(shown -> shown == ParticleTypes.SMOKE || SPARKS_AND_SMOKE.contains(shown))
        .toList();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.aWispGunLeavesOneWispAShotWhateverItsSmokeStat",
      tickLimit = TestPlayers.READY + 5)
  public void aWispGunLeavesOneWispAShotWhateverItsSmokeStat(final TestContext context) {
    GunKit.isolate(
        GunKit.override(GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.SMOKE, 8.0));
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shoot(context, shooter, pistol());
          for (final ServerPlayerEntity player : List.of(shooter, watcher)) {
            context.assertEquals(
                ReceivedPackets.payloads(player, WispPayload.class),
                List.of(
                    new WispPayload(shooter.getId(), true, Optional.of(new Vec3d(8.0, 8.5, -1.0)))),
                "the wisps");
            context.assertEquals(particles(player), List.of(), "the puffs");
            context.assertEquals(ownSmoke(player), List.of(), "the puffs of their own gun");
          }
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.aSuppressedGunStillLeavesAWisp",
      tickLimit = TestPlayers.READY + 5)
  public void aSuppressedGunStillLeavesAWisp(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shoot(context, shooter, GunKit.fitted(pistol(), GunFixtures.SUPPRESSOR));
          context.assertEquals(
              ReceivedPackets.payloads(shooter, WispPayload.class).size(), 1, "the wisps");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.aWispGunWithNoSmokeLeavesNoWisp",
      tickLimit = TestPlayers.READY + 5)
  public void aWispGunWithNoSmokeLeavesNoWisp(final TestContext context) {
    GunKit.isolate(
        GunKit.override(GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.SMOKE, 0.0));
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shoot(context, shooter, pistol());
          context.assertEquals(
              ReceivedPackets.payloads(shooter, WispPayload.class), List.of(), "the wisps");
          context.assertEquals(ownSmoke(shooter), List.of(), "the puffs");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.aGunThatChoosesNoSmokePuffsAndOnlyItsShooterIsToldItIsTheirs",
      tickLimit = TestPlayers.READY + 5)
  public void aGunThatChoosesNoSmokePuffsAndOnlyItsShooterIsToldItIsTheirs(
      final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shoot(
              context,
              shooter,
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_BALL));
          context.assertEquals(ownSmoke(shooter), SPARKS_AND_SMOKE, "the shooter's own smoke");
          context.assertEquals(particles(shooter), List.of(), "the shooter's other smoke");
          context.assertEquals(particles(watcher), SPARKS_AND_SMOKE, "the watcher's smoke");
          context.assertEquals(ownSmoke(watcher), List.of(), "the watcher's own smoke");
          context.assertEquals(
              ReceivedPackets.payloads(watcher, WispPayload.class), List.of(), "the wisps");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.aFlashHiderLeavesTheWisp",
      tickLimit = TestPlayers.READY + 5)
  public void aFlashHiderLeavesTheWisp(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          shoot(context, shooter, GunKit.fitted(pistol(), GunFixtures.FLASH_HIDER));
          context.assertEquals(
              ReceivedPackets.payloads(shooter, WispPayload.class).size(), 1, "the wisps");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunSmokeGameTest.onlyTheShooterIsToldTheSmokeOfAMisfireIsTheirs",
      tickLimit = TestPlayers.READY + 5)
  public void onlyTheShooterIsToldTheSmokeOfAMisfireIsTheirs(final TestContext context) {
    GunKit.isolate(GunKit.misfiring());
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          final ItemStack gun =
              GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 19, GunFixtures.IRON_BALL);
          GunComponents.set(gun, GunComponents.state(gun).withWear(30));
          shooter.setStackInHand(Hand.MAIN_HAND, gun);
          context.assertEquals(
              Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null),
              GunShooting.Outcome.MISFIRE,
              "the outcome of a fully choked shot");
          final List<ParticleEffect> smoke = List.of(ParticleTypes.SMOKE);
          context.assertEquals(ownSmoke(shooter), smoke, "the shooter's own smoke");
          context.assertEquals(particles(shooter), List.of(), "the shooter's other smoke");
          context.assertEquals(particles(watcher), smoke, "the watcher's smoke");
          context.assertEquals(ownSmoke(watcher), List.of(), "the watcher's own smoke");
          TestPlayers.finish(context, shooter, watcher);
        });
  }
}
