package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class GoreCrawlGameTest implements FabricGameTest {

  static final int CUT = 1;
  static final float SWIMMING_PLAYER_HEIGHT = 0.6F;
  static final double CRAWL_PACE = 0.25;
  static final double ONE_ARM_CRAWL_PACE = 0.15;
  static final double ARMLESS_CRAWL_PACE = 0.10;
  static final BlockPos CEILING = GoreKit.VICTIM.up();
  static final BlockPos HORSE = new BlockPos(2, 2, 4);
  static final BlockPos BOAT = new BlockPos(6, 2, 4);
  private static final BlockPos BABY = new BlockPos(2, 2, 2);
  private static final float SHARE_MARGIN = 0.01F;

  private static void legless(final TestContext context, final LivingEntity body) {
    GoreKit.cut(context, body, "left_leg");
    GoreKit.cut(context, body, "right_leg");
  }

  private static void expectPace(
      final TestContext context, final String limbs, final double pace, final String why) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final double walk = husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
    context.runAtTick(
        CUT,
        () -> {
          legless(context, husk);
          for (final String arm : limbs.split(" ")) {
            if (!arm.isEmpty()) {
              GoreKit.cut(context, husk, arm);
            }
          }
        });
    context.runAtTick(
        CUT + 1,
        () -> {
          GoreKit.expectPace(
              context,
              husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              walk,
              pace,
              why);
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aLeglessBodyCrawlsAsLowAsASwimmingPlayer",
      tickLimit = 10)
  public void aLeglessBodyCrawlsAsLowAsASwimmingPlayer(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    context.runAtTick(CUT, () -> legless(context, husk));
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertEquals(husk.getPose(), EntityPose.SWIMMING, "a legless body lies low");
          context.assertTrue(
              husk.getHeight() <= SWIMMING_PLAYER_HEIGHT,
              "a crawler is no taller than a swimming player, not " + husk.getHeight());
          context.assertEquals(
              husk.getAttributeValue(EntityAttributes.GENERIC_JUMP_STRENGTH),
              0.0,
              "a crawler cannot jump");
          husk.setSprinting(true);
          context.assertFalse(husk.isSprinting(), "a crawler cannot sprint");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aLeglessBabyCrawlsAsLowAsASwimmingPlayerOfItsSize",
      tickLimit = 10)
  public void aLeglessBabyCrawlsAsLowAsASwimmingPlayerOfItsSize(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity grown = GoreKit.husk(context, 20.0F);
    final HuskEntity baby = GoreKit.mob(context, EntityType.HUSK, BABY);
    baby.setBaby(true);
    final float babyShare = baby.getHeight() / grown.getHeight();
    context.runAtTick(
        CUT,
        () -> {
          legless(context, grown);
          legless(context, baby);
        });
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertTrue(babyShare < 0.75F, "a baby husk stands shorter than a grown one");
          context.assertEquals(grown.getPose(), EntityPose.SWIMMING, "a legless husk lies low");
          context.assertEquals(baby.getPose(), EntityPose.SWIMMING, "a legless baby lies low");
          final float crawlShare = baby.getHeight() / grown.getHeight();
          context.assertTrue(
              Math.abs(crawlShare - babyShare) <= SHARE_MARGIN,
              "a baby crawler is as much smaller than a grown crawler as it stands, not "
                  + baby.getHeight()
                  + " beside "
                  + grown.getHeight());
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aCrawlerIs75PercentSlowerThanItWalks",
      tickLimit = 10)
  public void aCrawlerIs75PercentSlowerThanItWalks(final TestContext context) {
    expectPace(context, "", CRAWL_PACE, "a crawler with both arms is 75% slower");
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aCrawlerWithOneArmIs85PercentSlower",
      tickLimit = 10)
  public void aCrawlerWithOneArmIs85PercentSlower(final TestContext context) {
    expectPace(context, "left_arm", ONE_ARM_CRAWL_PACE, "a crawler with one arm is 85% slower");
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aCrawlerWithNoArmsIs90PercentSlower",
      tickLimit = 10)
  public void aCrawlerWithNoArmsIs90PercentSlower(final TestContext context) {
    expectPace(
        context, "left_arm right_arm", ARMLESS_CRAWL_PACE, "a crawler with no arms is 90% slower");
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aCrawlerStandsOnlyWhereThereIsRoom",
      tickLimit = 12)
  public void aCrawlerStandsOnlyWhereThereIsRoom(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    context.runAtTick(CUT, () -> legless(context, husk));
    context.runAtTick(
        CUT + 2,
        () -> {
          context.assertEquals(husk.getPose(), EntityPose.SWIMMING, "the body lies low");
          context.setBlockState(CEILING, Blocks.STONE);
        });
    context.runAtTick(
        CUT + 3, () -> GoreKit.run(context, "gore body restore " + husk.getUuidAsString()));
    context.runAtTick(
        CUT + 5,
        () -> {
          context.assertEquals(
              husk.getPose(), EntityPose.SWIMMING, "a whole body stays low under a ceiling");
          context.setBlockState(CEILING, Blocks.AIR);
        });
    context.runAtTick(
        CUT + 7,
        () -> {
          context.assertEquals(
              husk.getPose(), EntityPose.STANDING, "a whole body stands once there is room");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aLeglessPlayerCrawlsAndRidesABoatButNoHorse",
      tickLimit = START + 5)
  public void aLeglessPlayerCrawlsAndRidesABoatButNoHorse(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = TestPlayers.join(context, GoreKit.VICTIM);
    final HorseEntity horse = GoreKit.mob(context, EntityType.HORSE, HORSE);
    final BoatEntity boat = context.spawnEntity(EntityType.BOAT, BOAT);
    context.runAtTick(START - 2, () -> legless(context, player));
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(player.getPose(), EntityPose.SWIMMING, "a legless player crawls");
          context.assertFalse(player.startRiding(horse), "a legless player cannot mount a horse");
          context.assertTrue(player.startRiding(boat), "a legless player rides a boat");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCrawlGameTest.aWholePlayerCrawlsWhileAModSaysSo",
      tickLimit = START + 5)
  public void aWholePlayerCrawlsWhileAModSaysSo(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final ServerPlayerEntity player = TestPlayers.join(context, GoreKit.VICTIM);
    final HorseEntity horse = GoreKit.mob(context, EntityType.HORSE, HORSE);
    context.runAtTick(
        START - 4,
        () -> {
          player.setSprinting(true);
          context.assertTrue(player.isSprinting(), "a whole player sprints");
          player.addCommandTag(GoreFixtures.CRAWLING);
        });
    context.runAtTick(
        START - 2,
        () -> {
          context.assertEquals(player.getPose(), EntityPose.SWIMMING, "a whole player crawls");
          context.assertFalse(player.isSprinting(), "a sprint stops when the crawl starts");
          player.setSprinting(true);
          context.assertFalse(player.isSprinting(), "a crawling player cannot sprint");
          context.assertFalse(player.startRiding(horse), "a crawling player cannot mount a horse");
          player.removeCommandTag(GoreFixtures.CRAWLING);
        });
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(player.getPose(), EntityPose.STANDING, "the player stands again");
          GoreKit.finish(context, player);
        });
  }
}
