package com.grahambartley.shared.testserver.gametest;

import com.grahambartley.shared.gametest.TestPlayerItems;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;

public final class TestPlayerItemsGameTest implements FabricGameTest {

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerItemsGameTest.holdPutsItemsInBothHands")
  public void holdPutsItemsInBothHands(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    TestPlayerItems.hold(player, new ItemStack(Items.BOW));
    context.assertTrue(player.getStackInHand(Hand.MAIN_HAND).isOf(Items.BOW), "main hand");

    TestPlayerItems.hold(player, new ItemStack(Items.STICK), new ItemStack(Items.SHIELD));
    context.assertTrue(player.getStackInHand(Hand.MAIN_HAND).isOf(Items.STICK), "main hand");
    context.assertTrue(player.getStackInHand(Hand.OFF_HAND).isOf(Items.SHIELD), "off hand");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerItemsGameTest.giveAddsItemsAndLeavesTheGivenStackAlone")
  public void giveAddsItemsAndLeavesTheGivenStackAlone(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    ItemStack arrows = new ItemStack(Items.ARROW, 16);

    context.assertTrue(TestPlayerItems.give(player, arrows), "the arrows fit");
    context.assertEquals(player.getInventory().count(Items.ARROW), 16, "arrows in the inventory");
    context.assertEquals(arrows.getCount(), 16, "the given stack is unchanged");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerItemsGameTest.aFullInventoryTakesNothingMore")
  public void aFullInventoryTakesNothingMore(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);

    TestPlayerItems.fillInventory(player);

    int slots = player.getInventory().main.size();
    context.assertEquals(
        player.getInventory().count(Items.STONE),
        slots * Items.STONE.getMaxCount(),
        "every main slot holds a full stack of stone");
    context.assertEquals(player.getInventory().getEmptySlot(), -1, "no main slot is empty");
    context.assertFalse(
        TestPlayerItems.give(player, new ItemStack(Items.ARROW)), "an arrow does not fit");
    context.assertEquals(player.getInventory().count(Items.ARROW), 0, "no arrow was taken");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerItemsGameTest.giveAddsWhatFitsWhenNotAllOfItFits")
  public void giveAddsWhatFitsWhenNotAllOfItFits(TestContext context) {
    ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    TestPlayerItems.fillInventory(player);
    player.getInventory().setStack(0, new ItemStack(Items.STONE, 60));
    ItemStack stone = new ItemStack(Items.STONE, 10);

    context.assertFalse(TestPlayerItems.give(player, stone), "not all of the stone fits");

    context.assertEquals(player.getInventory().getStack(0).getCount(), 64, "four stone fit");
    context.assertEquals(stone.getCount(), 10, "the given stack is unchanged");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "TestPlayerItemsGameTest.giveSaysWhenNotAllFitsForACreativePlayer")
  public void giveSaysWhenNotAllFitsForACreativePlayer(TestContext context) {
    ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(PlayerArena.STAND).creative());
    TestPlayerItems.fillInventory(player);
    player.getInventory().setStack(0, new ItemStack(Items.STONE, 60));

    context.assertFalse(
        TestPlayerItems.give(player, new ItemStack(Items.STONE, 10)), "not all of the stone fits");

    context.assertEquals(player.getInventory().getStack(0).getCount(), 64, "four stone fit");
    TestPlayers.finish(context, player);
  }
}
