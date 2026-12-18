package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.GunMods;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testserver.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunModsGameTest implements FabricGameTest {

  static final String BATCH = "gun-mods";
  static final int START = TestPlayers.READY;
  static final int SUPPRESSOR_SHOTS = 150;
  static final int FLIGHT_TICKS = GunKit.FLIGHT_TICKS;
  static final double HOLDER_SPEED = 0.9;
  static final double FLOAT_ROUNDING = 1.0E-4;
  static final float FACING_SHOOTER = 180.0F;
  static final double THROUGH_FULL_ARMOUR = 4.176;
  static final double THROUGH_QUARTER_ARMOUR = 5.904;
  static final double THROUGH_ZOMBIE_SKIN = 6.0;

  private static ItemStack suppressed() {
    return fitted(
        GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0),
        GunFixtures.SUPPRESSOR);
  }

  private static ItemStack fitted(final ItemStack gun, final Item mod) {
    GunMods.fit(gun, new ItemStack(mod), GunDefinitions.server()).orElseThrow();
    return gun;
  }

  private static GunStats stats(final ServerPlayerEntity player, final ItemStack gun) {
    player.setStackInHand(Hand.MAIN_HAND, gun);
    return ResolvedGun.of(player, Hand.MAIN_HAND, gun).orElseThrow().stats();
  }

  private static ItemStack chambering(final ItemStack gun, final Item round) {
    GunComponents.set(gun, GunComponents.state(gun).withChamber(new ItemStack(round)));
    return gun;
  }

  private static ItemStack pistolWith(final Item round) {
    return chambering(
        GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0), round);
  }

  private static ZombieEntity zombie(final TestContext context) {
    final ZombieEntity zombie = context.spawnEntity(EntityType.ZOMBIE, new BlockPos(2, 2, 5));
    zombie.setAiDisabled(true);
    zombie.setYaw(FACING_SHOOTER);
    zombie.setHeadYaw(FACING_SHOOTER);
    zombie.setBodyYaw(FACING_SHOOTER);
    return zombie;
  }

  private static double speed(final ServerPlayerEntity player) {
    return player.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 5)
  public void subsonicRoundsThroughASuppressorAreHeardAtFourBlocks(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = suppressed();
          context.assertEquals(
              stats(player, gun).get(GunStat.HEARD_AT), 8.0, "the suppressed hearing range");
          chambering(gun, GunFixtures.SUBSONIC_ROUND);
          context.assertEquals(
              stats(player, gun).get(GunStat.HEARD_AT),
              4.0,
              "the subsonic suppressed hearing range");
          final ItemStack bare =
              chambering(
                  GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0),
                  GunFixtures.SUBSONIC_ROUND);
          context.assertEquals(
              stats(player, bare).get(GunStat.HEARD_AT), 24.0, "the subsonic hearing range");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 5)
  public void aSuppressorWearsOutAfter150Shots(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = suppressed();
          context.assertEquals(
              stats(player, gun).get(GunStat.SUPPRESSED), 1.0, "a fitted suppressor quiets shots");
          player.setPitch(90.0F);
          for (int shot = 1; shot <= SUPPRESSOR_SHOTS; shot++) {
            GunComponents.set(
                gun,
                GunComponents.state(gun)
                    .withChamber(new ItemStack(GunFixtures.PISTOL_ROUND))
                    .withWear(0));
            context.assertEquals(
                Gunfire.fire(context.getWorld(), player, Hand.MAIN_HAND, gun, 0.0F, null),
                Gunfire.Outcome.FIRED,
                "the outcome of shot " + shot);
            final ItemStack fitted = GunComponents.state(gun).mods().get("muzzle");
            final Item expected =
                shot < SUPPRESSOR_SHOTS ? GunFixtures.SUPPRESSOR : GunFixtures.WORN_SUPPRESSOR;
            context.assertTrue(
                fitted != null && fitted.isOf(expected),
                "after shot " + shot + " the muzzle holds " + expected + ", not " + fitted);
          }
          final GunStats worn = stats(player, gun);
          context.assertEquals(
              worn.get(GunStat.HEARD_AT), 48.0, "the hearing range with a worn suppressor");
          context.assertEquals(
              worn.get(GunStat.SUPPRESSED), 0.0, "a worn suppressor no longer quiets shots");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 30)
  public void anExtendedMagazineHolds18RoundsToppedUpFromLooseRounds(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              fitted(
                  GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0),
                  GunFixtures.EXTENDED_MAGAZINE));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 12));
          player.getInventory().insertStack(new ItemStack(GunFixtures.PISTOL_ROUND, 10));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 26,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 26 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "the chambered round stays");
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(), 18, "the rounds in the magazine");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 4, "the loose rounds left");
          context.assertEquals(
              GunComponents.magazine(GunKit.carried(player, GunFixtures.SERVICE_MAGAZINE)).count(),
              0,
              "the rounds in the returned magazine");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 60)
  public void aDrumHolds60RoundsAndReloadsHalfAgainAsLong(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              fitted(
                  GunKit.magazineFed(GunFixtures.SUBMACHINE_GUN, GunFixtures.SMG_MAGAZINE, 0),
                  GunFixtures.DRUM_MAGAZINE));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SMG_MAGAZINE, 30));
          player.getInventory().insertStack(new ItemStack(GunFixtures.PISTOL_ROUND, 40));
          context.assertTrue(KeyedReloads.start(player), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 51,
        () -> context.assertTrue(KeyedReloads.reloading(player), "still reloading at 51 ticks"));
    context.runAtTick(
        START + 57,
        () -> {
          context.assertFalse(KeyedReloads.reloading(player), "the reload is done by 57 ticks");
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertEquals(
              GunComponents.magazine(state.magazine()).count(), 60, "the rounds in the drum");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 10, "the loose rounds left");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 10)
  public void aDrumSlowsItsHolderTo90PercentWhileHeld(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final double base =
        player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).getBaseValue();
    final double walking = base * HOLDER_SPEED;
    context.runAtTick(
        START,
        () ->
            player.setStackInHand(
                Hand.MAIN_HAND,
                fitted(
                    GunKit.magazineFed(GunFixtures.SUBMACHINE_GUN, GunFixtures.SMG_MAGAZINE, 30),
                    GunFixtures.DRUM_MAGAZINE)));
    context.runAtTick(
        START + 2,
        () -> {
          context.assertTrue(
              Math.abs(speed(player) - walking) < FLOAT_ROUNDING,
              "the holder walks at 90%: " + speed(player));
          player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        });
    context.runAtTick(
        START + 4,
        () -> {
          context.assertEquals(speed(player), base, "the speed with the gun put away");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 2 * FLIGHT_TICKS)
  public void armourPiercingRoundsCountArmourAsAQuarter(final TestContext context) {
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final float[] dealt = new float[2];
    final Item[] rounds = {GunFixtures.PISTOL_ROUND, GunFixtures.ARMOUR_PIERCING_ROUND};
    for (int shot = 0; shot < rounds.length; shot++) {
      final int index = shot;
      final long firedAt = START + (long) index * FLIGHT_TICKS;
      final ZombieEntity[] target = new ZombieEntity[1];
      context.runAtTick(
          firedAt,
          () -> {
            target[0] = zombie(context);
            target[0].equipStack(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            dealt[index] = target[0].getHealth();
            GunKit.fire(context, shooter, pistolWith(rounds[index]), target[0]);
          });
      context.runAtTick(
          firedAt + FLIGHT_TICKS - 1,
          () -> {
            dealt[index] -= target[0].getHealth();
            target[0].discard();
          });
    }
    context.runAtTick(
        START + 2 * FLIGHT_TICKS - 1,
        () -> {
          context.assertTrue(
              Math.abs(dealt[0] - THROUGH_FULL_ARMOUR) < FLOAT_ROUNDING,
              "6 through 10 armour and 2 toughness leaves 4.176: " + dealt[0]);
          context.assertTrue(
              Math.abs(dealt[1] - THROUGH_QUARTER_ARMOUR) < FLOAT_ROUNDING,
              "6 through a quarter of 10 armour, counted as 2, leaves 5.904: " + dealt[1]);
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = START + 2 * FLIGHT_TICKS)
  public void aShieldStopsARoundButNotAnArmourPiercingOne(final TestContext context) {
    final ServerPlayerEntity shooter = TestPlayers.join(context, new BlockPos(2, 2, 2));
    final ZombieEntity target = zombie(context);
    target.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.SHIELD));
    target.setCurrentHand(Hand.OFF_HAND);
    final float[] health = new float[3];
    context.runAtTick(
        START,
        () -> {
          context.assertTrue(target.isBlocking(), "the zombie holds its shield up");
          health[0] = target.getHealth();
          GunKit.fire(context, shooter, pistolWith(GunFixtures.PISTOL_ROUND), target);
        });
    context.runAtTick(
        START + FLIGHT_TICKS - 1,
        () -> {
          health[1] = target.getHealth();
          GunKit.fire(context, shooter, pistolWith(GunFixtures.ARMOUR_PIERCING_ROUND), target);
        });
    context.runAtTick(
        START + 2 * FLIGHT_TICKS - 1,
        () -> {
          health[2] = target.getHealth();
          context.assertEquals(health[1], health[0], "the health after the shield stops a round");
          context.assertTrue(
              Math.abs(health[1] - health[2] - THROUGH_ZOMBIE_SKIN) < FLOAT_ROUNDING,
              "an armour-piercing round goes through the shield: " + (health[1] - health[2]));
          TestPlayers.finish(context, shooter);
        });
  }
}
