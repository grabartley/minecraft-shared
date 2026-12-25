package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.Shooting;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class MusketoonGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final double GOLEM_HALF_WIDTH = 0.7;
  static final double SHOOTER_Z = 1.5;

  private static GunOverrides straight() {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.MUSKETOON, GunStat.CONE, 0.0);
    straight = GunKit.override(straight, GunFixtures.MUSKETOON, GunStat.KNOCKBACK, 0.0);
    straight = GunKit.override(straight, GunFixtures.MUSKETOON, GunStat.PUSH_BACK, 0.0);
    return straight;
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "MusketoonGameTest.tenPelletsLandAsOneBlowThatFallsAwayWithRange",
      tickLimit = START + 10)
  public void tenPelletsLandAsOneBlowThatFallsAwayWithRange(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 1));
    final double[] travels = {2, 6, 10};
    final float[] dealt = new float[travels.length];
    for (int shot = 0; shot < travels.length; shot++) {
      final int index = shot;
      context.runAtTick(
          START + index,
          () -> {
            final IronGolemEntity golem =
                GunKit.golemAt(
                    context, new Vec3d(2.5, 2, SHOOTER_Z + travels[index] + GOLEM_HALF_WIDTH));
            dealt[index] = GunKit.fire(context, shooter, loaded(), golem);
            golem.discard();
          });
    }
    context.runAtTick(
        START + travels.length,
        () -> {
          context.assertEquals(dealt[0], 20.0F, "the blow of ten pellets at 2 blocks");
          context.assertEquals(dealt[1], 15.0F, "the blow of ten pellets at 6 blocks");
          context.assertEquals(
              dealt[2], 4.0F, "the blow of ten pellets at 10 blocks, 25/7 rounded up to a point");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "MusketoonGameTest.aShotKicksTheShooterBackFromTheAim",
      tickLimit = START + 5)
  public void aShotKicksTheShooterBackFromTheAim(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final double[] before = new double[1];
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = loaded();
          player.setStackInHand(Hand.MAIN_HAND, gun);
          before[0] = player.getZ();
          context.assertEquals(
              Shooting.fire(context.getWorld(), player, Hand.MAIN_HAND, gun, 0.0F, null),
              GunShooting.Outcome.FIRED,
              "the outcome of a loaded musketoon's shot");
        });
    context.runAtTick(
        START + 2,
        () -> {
          context.assertTrue(
              player.getZ() < before[0],
              "a shot aimed south kicks the shooter north: " + before[0] + " to " + player.getZ());
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "MusketoonGameTest.aCreatureHitByFourPelletsOrMoreIsKnockedBack",
      tickLimit = START + 5)
  public void aCreatureHitByFourPelletsOrMoreIsKnockedBack(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final PigEntity target = context.spawnEntity(EntityType.PIG, new BlockPos(2, 2, 4));
    target.setAiDisabled(true);
    target.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(100.0);
    target.setHealth(100.0F);
    context.runAtTick(
        START,
        () -> {
          final float dealt = GunKit.fire(context, player, loaded(), target);
          context.assertEquals(dealt, 20.0F, "every pellet of a close shot lands");
          context.assertTrue(
              target.getVelocity().horizontalLength() > 0.0,
              "the target is knocked back: " + target.getVelocity());
          TestPlayers.finish(context, player);
        });
  }

  private static ItemStack loaded() {
    return GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_SHOT);
  }
}
