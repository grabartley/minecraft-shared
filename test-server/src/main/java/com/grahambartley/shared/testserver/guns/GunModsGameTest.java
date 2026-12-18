package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.fire.Gunfire;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.GunMods;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.testserver.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunModsGameTest implements FabricGameTest {

  static final String BATCH = "gun-mods";
  static final int START = TestPlayers.READY;
  static final int SUPPRESSOR_SHOTS = 150;

  private static ItemStack suppressed() {
    final ItemStack gun =
        GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 0);
    GunMods.fit(gun, new ItemStack(GunFixtures.SUPPRESSOR), GunDefinitions.server()).orElseThrow();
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
          player.setStackInHand(Hand.MAIN_HAND, gun);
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
          context.assertEquals(
              stats(player, gun).get(GunStat.HEARD_AT),
              48.0,
              "the hearing range with a worn suppressor");
          TestPlayers.finish(context, player);
        });
  }
}
