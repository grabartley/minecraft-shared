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
  private static final Identifier MISSING = Identifier.of("grahambartley_test_server", "missing");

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
