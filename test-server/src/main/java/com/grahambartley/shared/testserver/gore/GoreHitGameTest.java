package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.gore.api.Spray;
import com.grahambartley.shared.gore.spray.SprayPayload;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.GunEntities;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;

public final class GoreHitGameTest implements FabricGameTest {

  static final double ENTRY_HEIGHT = 1.2;
  static final float SOUTH = 90.0F;
  static final Vec3d SLOPING_DOWN = new Vec3d(0.0, -0.5, 3.0);
  static final float ENTRY_TOLERANCE = 1.0E-4F;

  private static DamageSource shotFromTheNorth(final TestContext context, final LivingEntity at) {
    final BulletEntity bullet = GunEntities.BULLET.create(context.getWorld());
    final Vec3d entry = new Vec3d(at.getX(), at.getY() + ENTRY_HEIGHT, at.getBoundingBox().minZ);
    bullet.setPosition(entry.subtract(SLOPING_DOWN));
    bullet.setVelocity(SLOPING_DOWN);
    return at.getDamageSources().arrow(bullet, null);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreHitGameTest.aShotSpraysBloodFromWhereItWentIn",
      tickLimit = START + 5)
  public void aShotSpraysBloodFromWhereItWentIn(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final ServerPlayerEntity victim = TestPlayers.join(context, GoreKit.VICTIM);
    context.runAtTick(
        START,
        () -> {
          GoreKit.hearsSprays(victim);
          GoreKit.sprays(victim);
          GoreKit.hit(victim, shotFromTheNorth(context, victim), 2.0F);
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(
              GoreFixtures.sprays(victim), List.of(Optional.of(Spray.SHOT)), "the hit sprays");
          final List<SprayPayload> sent = GoreKit.sprays(victim);
          context.assertEquals(sent.size(), 1, "the sprays sent");
          final SprayPayload spray = sent.getFirst();
          context.assertEquals(spray.spray(), Spray.SHOT, "a shot's spray");
          context.assertFalse(spray.sever(), "a shot is not a cut");
          context.assertEquals(spray.sprayYaw(), SOUTH, "the spray goes the way the shot went");
          final float entry = (float) (ENTRY_HEIGHT / victim.getHeight());
          context.assertTrue(
              Math.abs(spray.entryShare() - entry) < ENTRY_TOLERANCE,
              "the spray starts where the ball went in, at "
                  + entry
                  + " of the body, not "
                  + spray.entryShare());
          GoreKit.finish(context, victim);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreHitGameTest.aPlainBlowSpraysNothing",
      tickLimit = START + 5)
  public void aPlainBlowSpraysNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(START, () -> fighter.attack(husk));
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(
              GoreFixtures.sprays(husk), List.of(Optional.empty()), "a sword blow sprays nothing");
          GoreKit.finish(context, fighter);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreHitGameTest.aBloodlessBodySpraysNothingWhenShot",
      tickLimit = 10)
  public void aBloodlessBodySpraysNothingWhenShot(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final IronGolemEntity golem = GoreKit.mob(context, EntityType.IRON_GOLEM, GoreKit.VICTIM);
    context.runAtTick(1, () -> GoreKit.hit(golem, shotFromTheNorth(context, golem), 2.0F));
    context.runAtTick(
        2,
        () -> {
          context.assertTrue(golem.getHealth() < golem.getMaxHealth(), "the shot landed");
          context.assertEquals(
              GoreFixtures.sprays(golem), List.of(Optional.empty()), "a bloodless body's spray");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreHitGameTest.aHitReadsItsBlowOnce",
      tickLimit = 10)
  public void aHitReadsItsBlowOnce(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final HuskEntity attacker = GoreKit.mob(context, EntityType.HUSK, GoreKit.FIGHTER);
    context.runAtTick(1, () -> GoreKit.hit(husk, GoreKit.blowFrom(attacker), 4.0F));
    context.runAtTick(
        2,
        () -> {
          context.assertTrue(husk.isAlive(), "the hit did not kill");
          context.assertEquals(GoreFixtures.blows(husk), 1, "the blow readings for one hit");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreHitGameTest.aKillingHitReadsItsBlowOnce",
      tickLimit = 10)
  public void aKillingHitReadsItsBlowOnce(final TestContext context) {
    GoreKit.settings(context, GoreKit.NEVER);
    final HuskEntity husk = GoreKit.husk(context, 3.0F);
    final HuskEntity attacker = GoreKit.mob(context, EntityType.HUSK, GoreKit.FIGHTER);
    context.runAtTick(1, () -> GoreKit.hit(husk, GoreKit.blowFrom(attacker), 6.0F));
    context.runAtTick(
        2,
        () -> {
          context.assertTrue(husk.isDead(), "the hit killed");
          context.assertEquals(GoreFixtures.blows(husk), 1, "the blow readings for one hit");
          GoreKit.finish(context);
        });
  }
}
