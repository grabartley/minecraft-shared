package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class GoreAimGameTest implements FabricGameTest {

  static final double LEG = 0.2;
  static final double ARM = 0.6;
  static final double HEAD = 0.9;
  static final double RIGHT_LIMB = 0.5;
  static final double RIGHT_ARM = 0.8;
  static final double TRUNK = 0.0;
  static final float OPEN_HEALTH = 10.0F;
  static final float BLOW = 4.0F;
  static final float MASSIVE_HEALTH = 16.0F;
  static final float MASSIVE_BLOW = 10.0F;
  static final long COOLDOWN = 200L;

  private static void swing(
      final TestContext context,
      final ServerPlayerEntity fighter,
      final HuskEntity husk,
      final double height,
      final double side) {
    swing(context, fighter, husk, height, side, () -> {});
  }

  private static void swing(
      final TestContext context,
      final ServerPlayerEntity fighter,
      final HuskEntity husk,
      final double height,
      final double side,
      final Runnable before) {
    context.runAtTick(
        START,
        () -> {
          before.run();
          GoreKit.aim(fighter, husk, height, side);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), BLOW);
        });
  }

  private static void expectParts(
      final TestContext context,
      final HuskEntity husk,
      final Set<BodyPart> parts,
      final String why,
      final ServerPlayerEntity... players) {
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the blow landed");
          context.assertEquals(Bodies.state(husk).parts().keySet(), parts, why);
          GoreKit.finish(context, players);
        });
  }

  private static Runnable lostAgo(
      final TestContext context, final HuskEntity husk, final BodyPart part, final long ago) {
    return () ->
        Bodies.keep(husk, BodyState.WHOLE.cut(part, context.getWorld().getTime() - ago, 0));
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aModCanTakeTheHeadOnAKillingBlowAimedAtIt",
      tickLimit = START + 5)
  public void aModCanTakeTheHeadOnAKillingBlowAimedAtIt(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, BLOW - 1.0F);
    husk.addCommandTag(GoreFixtures.BEHEADED);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, HEAD, TRUNK);
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(husk.isDead(), "the blow killed the husk");
          context.assertEquals(
              Bodies.state(husk).parts().keySet(), Set.of(BodyPart.HEAD), "the parts it lost");
          GoreKit.finish(context, fighter);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aSightOnTheLeftArmTakesTheLeftArm",
      tickLimit = START + 5)
  public void aSightOnTheLeftArmTakesTheLeftArm(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, ARM, -RIGHT_ARM);
    expectParts(context, husk, Set.of(BodyPart.LEFT_ARM), "the arm the sight met", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aSightOnTheRightArmTakesTheRightArm",
      tickLimit = START + 5)
  public void aSightOnTheRightArmTakesTheRightArm(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, ARM, RIGHT_ARM);
    expectParts(context, husk, Set.of(BodyPart.RIGHT_ARM), "the arm the sight met", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aSightOnTheLeftLegTakesTheLeftLeg",
      tickLimit = START + 5)
  public void aSightOnTheLeftLegTakesTheLeftLeg(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, LEG, -RIGHT_LIMB);
    expectParts(context, husk, Set.of(BodyPart.LEFT_LEG), "the leg the sight met", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBlowOnTheTrunkTakesNothing",
      tickLimit = START + 5)
  public void aBlowOnTheTrunkTakesNothing(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, ARM, TRUNK);
    expectParts(context, husk, Set.of(), "a blow on the trunk severs nothing", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBlowAtTheHeadTakesNothingWhileTheVictimLives",
      tickLimit = START + 5)
  public void aBlowAtTheHeadTakesNothingWhileTheVictimLives(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(context, fighter, husk, HEAD, TRUNK);
    expectParts(context, husk, Set.of(), "a living head stays on", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aShotTakesThePartAtItsPointOfImpact",
      tickLimit = START + 5)
  public void aShotTakesThePartAtItsPointOfImpact(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, MASSIVE_HEALTH);
    final ServerPlayerEntity archer = GoreKit.fighter(context, Items.BOW);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(archer, husk, HEAD, TRUNK);
          final Box body = husk.getBoundingBox();
          final ArrowEntity arrow = new ArrowEntity(EntityType.ARROW, context.getWorld());
          arrow.setOwner(archer);
          arrow.setPosition(
              new Vec3d(
                  husk.getX() + RIGHT_ARM * body.getLengthX() / 2.0,
                  body.minY + ARM * body.getLengthY(),
                  body.minZ - 0.1));
          arrow.setVelocity(0.0, 0.0, 0.5);
          GoreKit.hit(husk, husk.getDamageSources().arrow(arrow, archer), MASSIVE_BLOW);
        });
    expectParts(
        context,
        husk,
        Set.of(BodyPart.RIGHT_ARM),
        "the shot takes the arm it struck, not the part the archer looked at",
        archer);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBlastTakesOneLimb",
      tickLimit = START + 5)
  public void aBlastTakesOneLimb(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, MASSIVE_HEALTH);
    context.runAtTick(
        START,
        () -> GoreKit.hit(husk, husk.getDamageSources().explosion(null, null), MASSIVE_BLOW));
    context.runAtTick(
        START + 1,
        () -> {
          final Map<BodyPart, ?> parts = Bodies.state(husk).parts();
          context.assertEquals(parts.size(), 1, "the parts a blast takes");
          context.assertTrue(
              parts.keySet().iterator().next().limb(), "a blast takes a limb, not the head");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aPartAlreadyGoneIsNotCutAgain",
      tickLimit = START + 5)
  public void aPartAlreadyGoneIsNotCutAgain(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    final long[] cutAt = new long[1];
    final Runnable lost = lostAgo(context, husk, BodyPart.RIGHT_LEG, 2 * COOLDOWN);
    swing(
        context,
        fighter,
        husk,
        LEG,
        RIGHT_LIMB,
        () -> {
          lost.run();
          cutAt[0] = Bodies.state(husk).lastCutAt();
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertTrue(husk.getHealth() < OPEN_HEALTH, "the blow landed");
          context.assertEquals(
              Bodies.state(husk).lastCutAt(), cutAt[0], "the body's last cut is the old one");
          context.assertEquals(
              Bodies.state(husk).parts().keySet(), Set.of(BodyPart.RIGHT_LEG), "the parts lost");
          GoreKit.finish(context, fighter);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBodysSecondLegCanBeCut",
      tickLimit = START + 5)
  public void aBodysSecondLegCanBeCut(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(
        context,
        fighter,
        husk,
        LEG,
        -RIGHT_LIMB,
        lostAgo(context, husk, BodyPart.RIGHT_LEG, 2 * COOLDOWN));
    expectParts(context, husk, Set.of(BodyPart.RIGHT_LEG, BodyPart.LEFT_LEG), "both legs", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.twoBlowsInOneTickTakeOnePart",
      tickLimit = START + 5)
  public void twoBlowsInOneTickTakeOnePart(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(
        START,
        () -> {
          GoreKit.aim(fighter, husk, LEG, RIGHT_LIMB);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), BLOW);
          GoreKit.aim(fighter, husk, LEG, -RIGHT_LIMB);
          GoreKit.hit(husk, GoreKit.blowFrom(fighter), BLOW);
        });
    context.runAtTick(
        START + 1,
        () -> {
          context.assertEquals(
              husk.getHealth(), OPEN_HEALTH - 2 * BLOW, "both blows landed in full");
          context.assertEquals(
              Bodies.state(husk).parts().keySet(), Set.of(BodyPart.RIGHT_LEG), "one part");
          GoreKit.finish(context, fighter);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBodyCutUnderTenSecondsAgoLosesNothingMore",
      tickLimit = START + 5)
  public void aBodyCutUnderTenSecondsAgoLosesNothingMore(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(
        context,
        fighter,
        husk,
        LEG,
        RIGHT_LIMB,
        lostAgo(context, husk, BodyPart.LEFT_ARM, COOLDOWN - 1));
    expectParts(
        context, husk, Set.of(BodyPart.LEFT_ARM), "nothing more within 10 seconds", fighter);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreAimGameTest.aBodyCutTenSecondsAgoCanLoseAnotherPart",
      tickLimit = START + 5)
  public void aBodyCutTenSecondsAgoCanLoseAnotherPart(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, OPEN_HEALTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    swing(
        context,
        fighter,
        husk,
        LEG,
        RIGHT_LIMB,
        lostAgo(context, husk, BodyPart.LEFT_ARM, COOLDOWN));
    expectParts(
        context,
        husk,
        Set.of(BodyPart.LEFT_ARM, BodyPart.RIGHT_LEG),
        "a part 10 seconds after the last",
        fighter);
  }
}
