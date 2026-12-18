package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.Flight;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.rule.HitZone;
import com.grahambartley.shared.testserver.TestPlayers;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class GunTargetsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 7);
  static final double HEAD_DAMAGE = 2.0;

  private static GunOverrides straight() {
    GunOverrides straight =
        GunKit.override(GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.STEADY_SPREAD, 0.0);
    straight = GunKit.override(straight, GunFixtures.SERVICE_PISTOL, GunStat.MOVING_SPREAD, 0.0);
    return GunKit.override(straight, GunFixtures.SERVICE_PISTOL, GunStat.HEAD_DAMAGE, HEAD_DAMAGE);
  }

  private static ItemStack loaded() {
    return GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0);
  }

  private static <T extends MobEntity> void landsOn(
      final TestContext context, final EntityType<T> type, final Consumer<T> setUp) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final AtomicReference<T> target = new AtomicReference<>();
    final float[] before = new float[1];
    context.runAtTick(
        START,
        () -> {
          target.set(context.spawnEntity(type, TARGET));
          target.get().setAiDisabled(true);
          setUp.accept(target.get());
          before[0] = target.get().getHealth();
          GunKit.fire(context, shooter, loaded(), target.get());
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(
              target.get().getHealth() < before[0],
              "a bullet hurts the " + type.getUntranslatedName() + ": " + target.get().getHealth());
          context.assertTrue(
              target
                  .get()
                  .getPos()
                  .isInRange(Vec3d.ofBottomCenter(context.getAbsolutePos(TARGET)), 1.0),
              "the " + type.getUntranslatedName() + " stays where it was hit");
          context.assertEquals(GunKit.bullets(context), 0, "the bullet is gone");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.anEndermanIsHitInsteadOfDodging",
      tickLimit = START + 20)
  public void anEndermanIsHitInsteadOfDodging(final TestContext context) {
    landsOn(context, EntityType.ENDERMAN, enderman -> {});
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.aBreezeIsHitInsteadOfDeflecting",
      tickLimit = START + 20)
  public void aBreezeIsHitInsteadOfDeflecting(final TestContext context) {
    landsOn(context, EntityType.BREEZE, breeze -> {});
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.aClosedShulkerIsHit",
      tickLimit = START + 20)
  public void aClosedShulkerIsHit(final TestContext context) {
    landsOn(
        context,
        EntityType.SHULKER,
        shulker ->
            context.assertTrue(
                ((ShulkerEntity) shulker).getOpenProgress(1.0F) == 0.0F, "the shell is shut"));
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.anArmouredWitherIsHit",
      tickLimit = START + 20)
  public void anArmouredWitherIsHit(final TestContext context) {
    landsOn(
        context,
        EntityType.WITHER,
        wither -> {
          wither.setHealth(wither.getMaxHealth() / 2.0F - 10.0F);
          context.assertTrue(
              ((WitherEntity) wither).shouldRenderOverlay(), "the wither is armoured");
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.aSittingDragonTakesBulletsInFull",
      tickLimit = START + 5)
  public void aSittingDragonTakesBulletsInFull(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final EnderDragonEntity dragon = context.spawnEntity(EntityType.ENDER_DRAGON, TARGET);
          dragon.setAiDisabled(true);
          dragon.getPhaseManager().setPhase(PhaseType.SITTING_SCANNING);
          final BulletEntity bullet =
              new BulletEntity(
                  context.getWorld(),
                  shooter,
                  new ItemStack(GunFixtures.PISTOL_ROUND),
                  loaded(),
                  Flight.NONE);
          final float taken =
              dragon
                  .getPhaseManager()
                  .getCurrent()
                  .modifyDamageTaken(
                      context.getWorld().getDamageSources().arrow(bullet, shooter), 10.0F);
          context.assertEquals(taken, 10.0F, "the damage a sitting dragon takes from a bullet");
          dragon.discard();
          TestPlayers.finish(context, shooter);
        });
  }

  private static void fireAt(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final IronGolemEntity golem,
      final double height) {
    final Box body = golem.getBoundingBox();
    final Vec3d point =
        new Vec3d(body.getCenter().x, body.minY + body.getLengthY() * height, body.minZ);
    context.assertEquals(
        HitZone.head(body, point), height > 1.0 - HitZone.HEAD_SHARE, "the zone aimed at");
    shooter.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, point);
    final ItemStack gun = loaded();
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Gunfire.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null),
        Gunfire.Outcome.FIRED,
        "the outcome of a clean loaded shot");
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunTargetsGameTest.aShotOnTheHeadDealsTheGunsHeadDamage",
      tickLimit = START + 2 * GunKit.FLIGHT_TICKS + 5)
  public void aShotOnTheHeadDealsTheGunsHeadDamage(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    final float[] health = new float[3];
    context.runAtTick(
        START,
        () -> {
          golem[0] = GunKit.golem(context, TARGET);
          health[0] = golem[0].getHealth();
          fireAt(context, shooter, golem[0], 0.5);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          health[1] = golem[0].getHealth();
          fireAt(context, shooter, golem[0], 0.9);
        });
    context.runAtTick(
        START + 2 * GunKit.FLIGHT_TICKS,
        () -> {
          health[2] = golem[0].getHealth();
          final float body = health[0] - health[1];
          final float head = health[1] - health[2];
          context.assertTrue(body > 0.0F, "the body shot lands: " + body);
          context.assertEquals(head, body * (float) HEAD_DAMAGE, "the head shot against " + body);
          TestPlayers.finish(context, shooter);
        });
  }
}
