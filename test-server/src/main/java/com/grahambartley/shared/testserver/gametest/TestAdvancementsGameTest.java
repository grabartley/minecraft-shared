package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.TestAdvancements;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

public final class TestAdvancementsGameTest implements FabricGameTest {

  private static final Identifier ROOT = Identifier.ofVanilla("story/root");
  private static final Identifier MISSING = Identifier.of("gb_test_server", "missing");
  private static final Identifier NETHER_BIOMES = Identifier.ofVanilla("nether/explore_nether");
  private static final Identifier ANY_FISH = Identifier.ofVanilla("husbandry/tactical_fishing");

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestAdvancementsGameTest.anAdvancementIsEarnedOnceItsCriteriaAre")
  public void anAdvancementIsEarnedOnceItsCriteriaAre(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    AdvancementEntry root = context.getWorld().getServer().getAdvancementLoader().get(ROOT);
    context.assertFalse(TestAdvancements.hasEarned(player, ROOT), "not earned at first");
    context.assertEquals(TestAdvancements.criteriaEarned(player, ROOT), 0, "no criteria yet");

    root.value()
        .criteria()
        .keySet()
        .forEach(criterion -> player.getAdvancementTracker().grantCriterion(root, criterion));

    context.assertTrue(TestAdvancements.hasEarned(player, ROOT), "earned");
    context.assertEquals(
        TestAdvancements.criteriaEarned(player, ROOT),
        root.value().criteria().size(),
        "every criterion counted");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestAdvancementsGameTest.theProgressBarFillsAsRequirementsAreMet")
  public void theProgressBarFillsAsRequirementsAreMet(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    context.assertEquals(TestAdvancements.progressBar(player, NETHER_BIOMES), 0.0F, "empty");

    grant(player, NETHER_BIOMES, "minecraft:warped_forest");
    context.assertEquals(
        TestAdvancements.progressBar(player, NETHER_BIOMES), 1.0F / 5.0F, "one biome of five");

    grant(player, ANY_FISH, "cod_bucket");
    context.assertEquals(
        TestAdvancements.progressBar(player, ANY_FISH), 1.0F, "any one fish fills the bar");
    TestPlayers.finish(context, player);
  }

  private static void grant(ServerPlayerEntity player, Identifier id, String criterion) {
    player
        .getAdvancementTracker()
        .grantCriterion(player.getServer().getAdvancementLoader().get(id), criterion);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestAdvancementsGameTest.anUnknownAdvancementIsRefused")
  public void anUnknownAdvancementIsRefused(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    try {
      TestAdvancements.hasEarned(player, MISSING);
      context.assertTrue(false, "an unknown advancement is refused");
    } catch (IllegalArgumentException expected) {
      context.assertTrue(expected.getMessage().contains(MISSING.toString()), "names it");
    }
    TestPlayers.finish(context, player);
  }
}
