package com.grahambartley.shared.testserver.menus;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.TestPlayerItems;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.recipe.FillGridPayload;
import com.grahambartley.shared.testserver.gametest.PlayerArena;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;

public final class RecipePanelGameTest implements FabricGameTest {

  private static final BlockPos BENCH = PlayerArena.STAND.north(2);
  private static final Identifier PICKAXE = Identifier.ofVanilla("wooden_pickaxe");
  private static final Identifier NOT_LISTED = Identifier.ofVanilla("stone");

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aClickFillsTheGridAndTheResultCanBeTaken")
  public void aClickFillsTheGridAndTheResultCanBeTaken(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    give(player, new ItemStack(Items.OAK_PLANKS, 7), new ItemStack(Items.STICK, 5));
    final Map<Item, Integer> before = held(player);

    click(player, PICKAXE, false);

    context.assertTrue(
        gridCounts(player).equals(List.of(1, 1, 1, 0, 1, 0, 0, 1, 0)), "one pickaxe is laid out");
    context.assertTrue(held(player).equals(before), "every item is still there");
    player.currentScreenHandler.quickMove(player, BenchScreenHandler.RESULT);
    context.assertEquals(
        1, player.getInventory().count(Items.WOODEN_PICKAXE), "pickaxes the player made");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aShiftClickFillsTheGridFromAFullInventory")
  public void aShiftClickFillsTheGridFromAFullInventory(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    TestPlayerItems.fillInventory(player);
    player.getInventory().setStack(3, new ItemStack(Items.FLINT, 64));
    player.getInventory().setStack(20, new ItemStack(Items.STICK, 9));
    player.getInventory().setStack(30, new ItemStack(Items.FEATHER, 3));
    final Map<Item, Integer> before = held(player);

    click(player, BenchRecipes.ARROW_BUNDLE.id(), true);

    context.assertTrue(
        gridCounts(player).equals(List.of(48, 3, 3, 0, 0, 0, 0, 0, 0)), "three sets are laid out");
    context.assertTrue(held(player).equals(before), "every item is still there");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.theRecipeThePlayerPicksIsTheOneMade")
  public void theRecipeThePlayerPicksIsTheOneMade(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    give(
        player,
        new ItemStack(Items.FLINT, 16),
        new ItemStack(Items.STICK),
        new ItemStack(Items.FEATHER));

    click(player, BenchRecipes.SPECTRAL_BUNDLE.id(), false);
    context.assertTrue(result(player).isOf(Items.SPECTRAL_ARROW), "spectral arrows are offered");
    click(player, BenchRecipes.ARROW_BUNDLE.id(), false);
    context.assertTrue(result(player).isOf(Items.ARROW), "arrows are offered");
    click(player, BenchRecipes.SPECTRAL_BUNDLE.id(), false);
    player.currentScreenHandler.quickMove(player, BenchScreenHandler.RESULT);

    context.assertEquals(
        64, player.getInventory().count(Items.SPECTRAL_ARROW), "spectral arrows the player made");
    context.assertTrue(gridCounts(player).stream().allMatch(count -> count == 0), "empty grid");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aCheaperRecipeIsNotChargedAsADearerOne")
  public void aCheaperRecipeIsNotChargedAsADearerOne(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    give(
        player,
        new ItemStack(Items.FLINT, 20),
        new ItemStack(Items.STICK, 20),
        new ItemStack(Items.FEATHER, 20));

    click(player, Identifier.ofVanilla("arrow"), true);
    context.assertEquals(4, result(player).getCount(), "arrows offered");
    player.currentScreenHandler.quickMove(player, BenchScreenHandler.RESULT);

    context.assertEquals(4, player.getInventory().count(Items.ARROW), "arrows the player made");
    context.assertTrue(
        gridCounts(player).equals(List.of(0, 19, 0, 0, 19, 0, 0, 19, 0)), "one of each is used");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.nothingMovesWhenTheGridCannotBeEmptied")
  public void nothingMovesWhenTheGridCannotBeEmptied(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    TestPlayerItems.fillInventory(player);
    player.getInventory().setStack(0, new ItemStack(Items.OAK_PLANKS, 3));
    player.getInventory().setStack(1, new ItemStack(Items.STICK, 2));
    player.currentScreenHandler.getSlot(5).setStack(new ItemStack(Items.DIAMOND, 2));
    final Map<Item, Integer> before = held(player);

    click(player, PICKAXE, false);

    context.assertTrue(
        gridCounts(player).equals(List.of(0, 0, 0, 0, 2, 0, 0, 0, 0)), "the diamonds stay put");
    context.assertTrue(held(player).equals(before), "every item is still there");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aRecipeTheStationDoesNotListDoesNothing")
  public void aRecipeTheStationDoesNotListDoesNothing(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    give(player, new ItemStack(Items.COBBLESTONE, 9));
    context.assertTrue(
        context.getWorld().getRecipeManager().get(NOT_LISTED).isPresent(), "the recipe is real");

    click(player, NOT_LISTED, false);

    context.assertTrue(gridCounts(player).stream().allMatch(count -> count == 0), "empty grid");
    context.assertEquals(9, player.getInventory().count(Items.COBBLESTONE), "cobblestone kept");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aPlayerWithNoStationOpenMovesNothing")
  public void aPlayerWithNoStationOpenMovesNothing(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    give(player, new ItemStack(Items.OAK_PLANKS, 7), new ItemStack(Items.STICK, 5));

    click(player, PICKAXE, false);

    context.assertFalse(RecipeStation.fill(player, PICKAXE, false), "nothing to fill");
    context.assertEquals(7, player.getInventory().count(Items.OAK_PLANKS), "planks kept");
    context.assertEquals(5, player.getInventory().count(Items.STICK), "sticks kept");
    context.assertTrue(
        player.playerScreenHandler.getCraftingInput().isEmpty(), "their own grid is empty");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.aSpectatorOrAPlayerOutOfReachMovesNothing")
  public void aSpectatorOrAPlayerOutOfReachMovesNothing(final TestContext context) {
    final ServerPlayerEntity player = atBench(context);
    give(player, new ItemStack(Items.OAK_PLANKS, 7), new ItemStack(Items.STICK, 5));

    player.changeGameMode(GameMode.SPECTATOR);
    context.assertFalse(RecipeStation.fill(player, PICKAXE, false), "a spectator only looks");
    player.changeGameMode(GameMode.SURVIVAL);
    context.setBlockState(BENCH, Blocks.AIR);
    context.assertFalse(RecipeStation.fill(player, PICKAXE, false), "the bench is gone");

    context.assertTrue(gridCounts(player).stream().allMatch(count -> count == 0), "empty grid");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = PlayerArena.TEMPLATE,
      batchId = "RecipePanelGameTest.twoPlayersAtOneBenchFillTheirOwnGrids")
  public void twoPlayersAtOneBenchFillTheirOwnGrids(final TestContext context) {
    final ServerPlayerEntity first = atBench(context);
    final ServerPlayerEntity second = atBench(context);
    give(first, new ItemStack(Items.OAK_PLANKS, 3), new ItemStack(Items.STICK, 2));
    give(second, new ItemStack(Items.BIRCH_PLANKS, 3), new ItemStack(Items.STICK, 2));
    final Map<Item, Integer> firstBefore = held(first);
    final Map<Item, Integer> secondBefore = held(second);

    click(first, PICKAXE, false);
    click(second, PICKAXE, false);

    context.assertTrue(held(first).equals(firstBefore), "the first player's items");
    context.assertTrue(held(second).equals(secondBefore), "the second player's items");
    context.assertTrue(
        first.getInventory().isEmpty() && second.getInventory().isEmpty(), "both grids filled");
    TestPlayers.finish(context, first, second);
  }

  private static ServerPlayerEntity atBench(final TestContext context) {
    context.setBlockState(BENCH, MenusFixtures.BENCH);
    final ServerPlayerEntity player = TestPlayers.join(context, PlayerArena.STAND);
    player.changeGameMode(GameMode.SURVIVAL);
    ClientActions.useOn(context, player, BENCH, Direction.SOUTH);
    context.assertTrue(
        player.currentScreenHandler instanceof BenchScreenHandler, "the bench is open");
    return player;
  }

  private static void give(final ServerPlayerEntity player, final ItemStack... stacks) {
    player.getInventory().clear();
    for (final ItemStack stack : stacks) {
      player.getInventory().insertStack(stack);
    }
  }

  private static void click(
      final ServerPlayerEntity player, final Identifier recipe, final boolean shift) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(new FillGridPayload(recipe, shift)));
  }

  private static ItemStack result(final ServerPlayerEntity player) {
    return player.currentScreenHandler.getSlot(BenchScreenHandler.RESULT).getStack();
  }

  private static List<ItemStack> grid(final ServerPlayerEntity player) {
    return player.currentScreenHandler.slots.subList(1, 10).stream()
        .map(slot -> slot.getStack())
        .toList();
  }

  private static List<Integer> gridCounts(final ServerPlayerEntity player) {
    return grid(player).stream().map(ItemStack::getCount).toList();
  }

  private static Map<Item, Integer> held(final ServerPlayerEntity player) {
    final Map<Item, Integer> counts = new HashMap<>();
    Stream.concat(player.getInventory().main.stream(), grid(player).stream())
        .filter(stack -> !stack.isEmpty())
        .forEach(stack -> counts.merge(stack.getItem(), stack.getCount(), Integer::sum));
    return counts;
  }
}
