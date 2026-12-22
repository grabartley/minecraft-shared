package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.Bashes;
import com.grahambartley.shared.guns.control.Inspections;
import com.grahambartley.shared.guns.control.Triggers;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.network.RecoilPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class GunHandlingGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 7);
  static final BlockPos FEET = new BlockPos(2, 2, 2);
  static final BlockPos CLOSE = new BlockPos(2, 2, 4);
  static final int DRAW_TICKS = 10;
  static final int SPRINT_TO_FIRE_TICKS = 4;
  static final double HALF_LOSS = 0.5;
  static final double VANILLA_KNOCKBACK = 0.4F;

  private static final Map<UUID, List<String>> CUES = new ConcurrentHashMap<>();

  static {
    GunEvents.CUE.register(
        (holder, hand, action) -> {
          final List<String> cues = CUES.get(holder.getUuid());
          if (cues != null) {
            cues.add(action);
          }
        });
  }

  private static List<String> cues(final ServerPlayerEntity player) {
    final List<String> cues = Collections.synchronizedList(new ArrayList<>());
    CUES.put(player.getUuid(), cues);
    return cues;
  }

  private static ItemStack pistol() {
    return GunKit.chambered(GunFixtures.SERVICE_PISTOL, 11);
  }

  private static ItemStack submachineGun() {
    return GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 11);
  }

  private static ItemStack musketoon() {
    return GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_SHOT);
  }

  private static GunOverrides straightPellets() {
    GunOverrides straight =
        GunKit.override(
            GunKit.straight(GunFixtures.MUSKETOON), GunFixtures.MUSKETOON, GunStat.CONE, 0.0);
    straight = GunKit.override(straight, GunFixtures.MUSKETOON, GunStat.KNOCKBACK, 0.0);
    return GunKit.override(straight, GunFixtures.MUSKETOON, GunStat.PUSH_BACK, 0.0);
  }

  private static void column(final TestContext context, final int z, final Block block) {
    context.setBlockState(new BlockPos(2, 2, z), block);
    context.setBlockState(new BlockPos(2, 3, z), block);
  }

  private static void door(final TestContext context, final int z) {
    final BlockState lower = Blocks.OAK_DOOR.getDefaultState();
    context.setBlockState(new BlockPos(2, 2, z), lower);
    context.setBlockState(new BlockPos(2, 3, z), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
  }

  private static void shootAt(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final LivingEntity target,
      final ItemStack gun) {
    shooter.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, target.getBoundingBox().getCenter());
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null),
        GunShooting.Outcome.FIRED,
        "the outcome of a clean loaded shot");
  }

  private static float[] openThenBlocked(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final Runnable block,
      final Supplier<ItemStack> loaded) {
    final float[] dealt = new float[2];
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    context.runAtTick(
        START,
        () -> {
          golem[0] = GunKit.golem(context, TARGET);
          dealt[0] = golem[0].getHealth();
          shootAt(context, shooter, golem[0], loaded.get());
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          dealt[0] -= golem[0].getHealth();
          golem[0].discard();
          block.run();
          golem[0] = GunKit.golem(context, TARGET);
          dealt[1] = golem[0].getHealth();
          shootAt(context, shooter, golem[0], loaded.get());
        });
    context.runAtTick(START + 2 * GunKit.FLIGHT_TICKS - 1, () -> dealt[1] -= golem[0].getHealth());
    return dealt;
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aBulletPassesGlassAndAWoodenDoorLosingDamageAtEach",
      tickLimit = START + 2 * GunKit.FLIGHT_TICKS + 5)
  public void aBulletPassesGlassAndAWoodenDoorLosingDamageAtEach(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunKit.straight(GunFixtures.SERVICE_PISTOL),
            GunFixtures.SERVICE_PISTOL,
            GunStat.PENETRATION_LOSS,
            HALF_LOSS));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final float[] dealt =
        openThenBlocked(
            context,
            shooter,
            () -> {
              column(context, 3, Blocks.GLASS);
              door(context, 5);
            },
            GunHandlingGameTest::pistol);
    context.runAtTick(
        START + 2 * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(dealt[0] > 0.0F, "the open shot lands: " + dealt[0]);
          context.assertEquals(
              dealt[1],
              (float) Math.ceil(dealt[0] * HALF_LOSS * HALF_LOSS),
              "a shot through glass and a door, halved at each and rounded up, of " + dealt[0]);
          context.assertEquals(
              context.getBlockState(new BlockPos(2, 3, 3)).getBlock(),
              Blocks.GLASS,
              "the glass is not broken");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.stoneStopsABullet",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void stoneStopsABullet(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    context.runAtTick(
        START,
        () -> {
          column(context, 4, Blocks.STONE);
          golem[0] = GunKit.golem(context, TARGET);
          shootAt(context, shooter, golem[0], pistol());
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              golem[0].getHealth(), golem[0].getMaxHealth(), "the golem behind stone is unhurt");
          context.assertEquals(GunKit.bullets(context), 0, "the bullet is gone");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aBulletStopsAtTheBlockPastItsPenetration",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aBulletStopsAtTheBlockPastItsPenetration(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    context.runAtTick(
        START,
        () -> {
          column(context, 3, Blocks.GLASS);
          column(context, 4, Blocks.GLASS);
          column(context, 5, Blocks.GLASS);
          golem[0] = GunKit.golem(context, TARGET);
          shootAt(context, shooter, golem[0], pistol());
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              golem[0].getHealth(),
              golem[0].getMaxHealth(),
              "the golem behind a third glass block is unhurt");
          context.assertEquals(GunKit.bullets(context), 0, "the bullet is gone");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.pelletsPassGlassButNotStone",
      tickLimit = START + 3 * GunKit.FLIGHT_TICKS + 5)
  public void pelletsPassGlassButNotStone(final TestContext context) {
    GunKit.isolate(straightPellets());
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final float[] dealt =
        openThenBlocked(
            context,
            shooter,
            () -> column(context, 4, Blocks.GLASS),
            GunHandlingGameTest::musketoon);
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    context.runAtTick(
        START + 2 * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(dealt[0] > 0.0F, "the open pellets land: " + dealt[0]);
          context.assertTrue(
              dealt[1] > 0.0F && dealt[1] < dealt[0],
              "pellets through glass deal less: " + dealt[1] + " of " + dealt[0]);
          column(context, 4, Blocks.STONE);
          golem[0] = GunKit.golem(context, TARGET);
          shootAt(context, shooter, golem[0], musketoon());
        });
    context.runAtTick(
        START + 3 * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              golem[0].getHealth(), golem[0].getMaxHealth(), "pellets do not pass stone");
          TestPlayers.finish(context, shooter);
        });
  }

  private static void checkBash(
      final TestContext context, final ItemStack gun, final float damage) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final List<String> cues = cues(player);
    context.runAtTick(
        START,
        () -> {
          final IronGolemEntity golem = GunKit.golem(context, CLOSE);
          player.setStackInHand(Hand.MAIN_HAND, gun);
          player.lookAt(
              EntityAnchorArgumentType.EntityAnchor.EYES, golem.getBoundingBox().getCenter());
          context.assertTrue(Bashes.bash(player), "the bash goes off");
          context.assertEquals(
              golem.getMaxHealth() - golem.getHealth(), damage, "the damage of a bash");
          context.assertFalse(Bashes.bash(player), "a second bash at once is on cooldown");
          context.assertEquals(cues, List.of(GunEvents.BASH), "the bash cue");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHandlingGameTest.aOneHandedBashDealsThree",
      tickLimit = START + 5)
  public void aOneHandedBashDealsThree(final TestContext context) {
    checkBash(context, pistol(), 3.0F);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHandlingGameTest.aTwoHandedBashDealsFour",
      tickLimit = START + 5)
  public void aTwoHandedBashDealsFour(final TestContext context) {
    checkBash(context, submachineGun(), 4.0F);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHandlingGameTest.aBayonetRaisesTheBashToSix",
      tickLimit = START + 5)
  public void aBayonetRaisesTheBashToSix(final TestContext context) {
    checkBash(context, GunKit.fitted(pistol(), GunFixtures.BAYONET), 6.0F);
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHandlingGameTest.aBashKnocksTheTargetBackOnceLikeAPunch",
      tickLimit = START + 5)
  public void aBashKnocksTheTargetBackOnceLikeAPunch(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          final PigEntity pig = context.spawnEntity(EntityType.PIG, CLOSE);
          pig.setAiDisabled(true);
          pig.setVelocity(Vec3d.ZERO);
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.lookAt(
              EntityAnchorArgumentType.EntityAnchor.EYES, pig.getBoundingBox().getCenter());
          context.assertTrue(Bashes.bash(player), "the bash goes off");
          final Vec3d push = pig.getVelocity();
          final Vec3d away = pig.getPos().subtract(player.getPos()).multiply(1.0, 0.0, 1.0);
          context.assertTrue(
              push.horizontalLength() > 0.0 && push.x * away.x + push.z * away.z > 0.0,
              "the pig is pushed away from the player: " + push);
          context.assertTrue(
              Math.abs(push.horizontalLength() - VANILLA_KNOCKBACK) < 1.0E-6,
              "the push is the one knockback any hit gives: " + push.horizontalLength());
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHandlingGameTest.inspectingCuesOnlyWithAGunInTheMainHand",
      tickLimit = START + 5)
  public void inspectingCuesOnlyWithAGunInTheMainHand(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final List<String> cues = cues(player);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.OFF_HAND, pistol());
          context.assertFalse(
              Inspections.inspect(player), "a gun in the other hand is not inspected");
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          context.assertTrue(Inspections.inspect(player), "a gun in the main hand is inspected");
          context.assertEquals(cues, List.of(GunEvents.INSPECT), "the inspect cue");
          TestPlayers.finish(context, player);
        });
  }

  private static GunOverrides drawn() {
    return GunKit.override(
        GunOverrides.NONE, GunFixtures.SERVICE_PISTOL, GunStat.DRAW_TICKS, DRAW_TICKS);
  }

  private static GunShooting.Outcome fireHeld(
      final TestContext context, final ServerPlayerEntity player) {
    return Shooting.fire(
        context.getWorld(), player, Hand.MAIN_HAND, player.getMainHandStack(), 0.0F, null);
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aDrawnGunFiresOnlyAfterItsDrawTime",
      tickLimit = START + DRAW_TICKS + 5)
  public void aDrawnGunFiresOnlyAfterItsDrawTime(final TestContext context) {
    GunKit.isolate(drawn());
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          context.assertEquals(
              fireHeld(context, player), GunShooting.Outcome.NOT_READY, "a shot as it is drawn");
        });
    context.runAtTick(
        START + DRAW_TICKS - 1,
        () ->
            context.assertEquals(
                fireHeld(context, player),
                GunShooting.Outcome.NOT_READY,
                "a shot one tick before the draw ends"));
    context.runAtTick(
        START + DRAW_TICKS,
        () -> {
          context.assertEquals(
              fireHeld(context, player), GunShooting.Outcome.FIRED, "a shot once it is drawn");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aTriggerPulledDuringTheDrawFiresWhenItEnds",
      tickLimit = START + 2 * DRAW_TICKS)
  public void aTriggerPulledDuringTheDrawFiresWhenItEnds(final TestContext context) {
    GunKit.isolate(drawn());
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    final List<Long> shots =
        GunKit.shotTicks(context, player, START - 1, START + 2 * DRAW_TICKS, false);
    final long[] drawnAt = new long[1];
    context.runAtTick(
        START,
        () -> {
          drawnAt[0] = context.getWorld().getTime();
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          Triggers.pull(player);
          Triggers.release(player);
        });
    context.runAtTick(
        START + 2 * DRAW_TICKS - 1,
        () -> {
          context.assertEquals(
              shots, List.of(drawnAt[0] + DRAW_TICKS), "the one shot, as the draw ends");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.sprintingCancelsAWaitingTrigger",
      tickLimit = START + 2 * DRAW_TICKS)
  public void sprintingCancelsAWaitingTrigger(final TestContext context) {
    GunKit.isolate(drawn());
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    final List<Long> shots =
        GunKit.shotTicks(context, player, START - 1, START + 2 * DRAW_TICKS, false);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          Triggers.pull(player);
          Triggers.release(player);
        });
    context.runAtTick(START + 3, () -> player.setSprinting(true));
    context.runAtTick(START + 4, () -> player.setSprinting(false));
    context.runAtTick(
        START + 2 * DRAW_TICKS - 1,
        () -> {
          context.assertEquals(shots, List.of(), "no shot after a sprint");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aGunFiresOnlyAfterItsSprintToFireTime",
      tickLimit = START + SPRINT_TO_FIRE_TICKS + 5)
  public void aGunFiresOnlyAfterItsSprintToFireTime(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunOverrides.NONE,
            GunFixtures.SERVICE_PISTOL,
            GunStat.SPRINT_TO_FIRE_TICKS,
            SPRINT_TO_FIRE_TICKS));
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    context.runAtTick(1, () -> player.setStackInHand(Hand.MAIN_HAND, pistol()));
    context.runAtTick(
        START,
        () -> {
          player.setSprinting(true);
          context.assertEquals(
              fireHeld(context, player), GunShooting.Outcome.NOT_READY, "a shot while sprinting");
        });
    context.runAtTick(START + 1, () -> player.setSprinting(false));
    context.runAtTick(
        START + SPRINT_TO_FIRE_TICKS,
        () ->
            context.assertEquals(
                fireHeld(context, player),
                GunShooting.Outcome.NOT_READY,
                "a shot one tick before the gun is back up"));
    context.runAtTick(
        START + 1 + SPRINT_TO_FIRE_TICKS,
        () -> {
          context.assertEquals(
              fireHeld(context, player), GunShooting.Outcome.FIRED, "a shot once the gun is up");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aGunAimsOnlyAfterItsSprintToFireTime",
      tickLimit = START + SPRINT_TO_FIRE_TICKS + 10)
  public void aGunAimsOnlyAfterItsSprintToFireTime(final TestContext context) {
    GunKit.isolate(
        GunKit.override(
            GunOverrides.NONE,
            GunFixtures.SERVICE_PISTOL,
            GunStat.SPRINT_TO_FIRE_TICKS,
            SPRINT_TO_FIRE_TICKS));
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    final int sprintEnds = START + 3;
    context.runAtTick(1, () -> player.setStackInHand(Hand.MAIN_HAND, pistol()));
    context.runAtTick(
        START,
        () -> {
          player.setSprinting(true);
          Aims.want(player, true);
        });
    context.runAtTick(
        sprintEnds,
        () -> {
          context.assertEquals(Aims.share(player), 0.0, "the aim while sprinting");
          context.assertTrue(player.isSprinting(), "a lowered aim does not stop the sprint");
          player.setSprinting(false);
        });
    context.runAtTick(
        sprintEnds + SPRINT_TO_FIRE_TICKS,
        () -> context.assertEquals(Aims.share(player), 0.0, "the aim before the gun is back up"));
    context.runAtTick(
        sprintEnds + SPRINT_TO_FIRE_TICKS + 1,
        () -> {
          final double share = Aims.share(player);
          context.assertTrue(share > 0.0, "the aim rises once the gun is up: " + share);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunHandlingGameTest.aHipShotBloomsTheNextAndTellsTheShooter",
      tickLimit = START + 5)
  public void aHipShotBloomsTheNextAndTellsTheShooter(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    ClientActions.declareChannels(player, RecoilPayload.ID.id());
    context.runAtTick(1, () -> player.setStackInHand(Hand.MAIN_HAND, pistol()));
    context.runAtEveryTick(() -> player.setOnGround(true));
    context.runAtTick(
        START,
        () -> {
          final GunStats stats = GunKit.stats(player, Hand.MAIN_HAND);
          final float hip = (float) stats.get(GunStat.HIP_SPREAD);
          final float bloom = (float) stats.get(GunStat.BLOOM);
          context.assertEquals(
              Unsteadiness.spread(player, stats, 0.0), hip, "the spread before a shot");
          ReceivedPackets.forget(player);
          context.assertEquals(
              fireHeld(context, player), GunShooting.Outcome.FIRED, "a clean hip shot");
          context.assertEquals(
              Unsteadiness.spread(player, stats, 0.0), hip + bloom, "the spread after a shot");
          final List<RecoilPayload> recoil = ReceivedPackets.payloads(player, RecoilPayload.class);
          context.assertEquals(recoil.size(), 1, "one recoil payload");
          context.assertEquals(recoil.get(0).bloom(), bloom, "the bloom the shooter is told");
          context.assertEquals(
              recoil.get(0).up(), (float) stats.get(GunStat.RECOIL), "the upward kick");
          context.assertTrue(
              Math.abs(recoil.get(0).side())
                  <= stats.get(GunStat.RECOIL) * stats.get(GunStat.SIDE_RECOIL),
              "the sideways kick stays within its share: " + recoil.get(0).side());
          TestPlayers.finish(context, player);
        });
  }
}
