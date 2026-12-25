package com.grahambartley.shared.menus.recipe;

import static com.grahambartley.shared.menus.TestRecipes.described;
import static com.grahambartley.shared.menus.TestRecipes.named;
import static com.grahambartley.shared.menus.TestRecipes.namedStack;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static com.grahambartley.shared.menus.TestRecipes.stacks;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecipeFitTest {

  private static final RecipeFit.CellRoom FULL_STACKS = (cell, stack) -> stack.getMaxCount();
  private static final StationIngredient ANY_PLANK = need(1, Items.OAK_PLANKS, Items.BIRCH_PLANKS);
  private static final StationIngredient OAK = need(1, Items.OAK_PLANKS);

  private static RecipeFit fit(
      final List<StationIngredient> cells, final RecipeFit.CellRoom room, final ItemStack... held) {
    return new RecipeFit(cells, Stock.of(stacks(held)), room);
  }

  @Test
  void anItemThatSuitsTwoIngredientsGoesWhereItIsNeeded() {
    final RecipeFit fit =
        fit(
            List.of(ANY_PLANK, OAK),
            FULL_STACKS,
            new ItemStack(Items.OAK_PLANKS),
            new ItemStack(Items.BIRCH_PLANKS));
    assertEquals(
        List.of("1 minecraft:birch_planks", "1 minecraft:oak_planks"),
        described(fit.filled(1).orElseThrow()));
    assertEquals(List.of(), fit.missingCells());
  }

  @Test
  void anItemIsNotCountedForTwoIngredientsAtOnce() {
    final RecipeFit fit =
        fit(List.of(ANY_PLANK, OAK), FULL_STACKS, new ItemStack(Items.OAK_PLANKS));
    assertTrue(fit.filled(1).isEmpty());
    assertEquals(List.of(1), fit.missingCells());
    assertEquals(0, fit.mostSets());
  }

  @Test
  void theMostSetsIsWhatTheItemsAllow() {
    final RecipeFit fit =
        fit(
            List.of(need(12, Items.FLINT), StationIngredient.NONE, need(1, Items.STICK)),
            FULL_STACKS,
            new ItemStack(Items.FLINT, 64),
            new ItemStack(Items.STICK, 4));
    assertEquals(4, fit.mostSets());
    assertEquals(
        List.of("48 minecraft:flint", "0 minecraft:air", "4 minecraft:stick"),
        described(fit.filled(4).orElseThrow()));
  }

  @Test
  void theMostSetsStopsAtAFullStack() {
    final ItemStack flint = new ItemStack(Items.FLINT, 64);
    assertEquals(
        5, fit(List.of(need(12, Items.FLINT)), FULL_STACKS, flint, flint.copy()).mostSets());
    assertEquals(
        16,
        fit(
                List.of(need(1, Items.ENDER_PEARL)),
                FULL_STACKS,
                new ItemStack(Items.ENDER_PEARL, 16),
                new ItemStack(Items.ENDER_PEARL, 16))
            .mostSets());
  }

  @Test
  void theMostSetsStopsAtWhatACellTakes() {
    assertEquals(
        3, fit(List.of(OAK), (cell, stack) -> 3, new ItemStack(Items.OAK_PLANKS, 9)).mostSets());
  }

  @Test
  void aBiggerFillMaySwapWhichItemGoesWhere() {
    final RecipeFit fit =
        fit(
            List.of(ANY_PLANK),
            FULL_STACKS,
            new ItemStack(Items.OAK_PLANKS, 2),
            new ItemStack(Items.BIRCH_PLANKS, 7));
    assertEquals(7, fit.mostSets());
  }

  @Test
  void aNamedItemIsUsedOnlyByAnIngredientThatAsksForIt() {
    final ItemStack twig = namedStack(Items.STICK, "Twig");
    assertTrue(fit(List.of(need(1, Items.STICK)), FULL_STACKS, twig).filled(1).isEmpty());
    assertTrue(fit(List.of(named(Items.STICK, "Twig")), FULL_STACKS, twig).filled(1).isPresent());
    assertTrue(
        fit(List.of(named(Items.STICK, "Twig")), FULL_STACKS, new ItemStack(Items.STICK))
            .filled(1)
            .isEmpty());
  }

  @Test
  void eachMissingCellIsNamed() {
    assertEquals(
        List.of(0, 3),
        fit(
                List.of(need(2, Items.FLINT), StationIngredient.NONE, OAK, need(1, Items.STICK)),
                FULL_STACKS,
                new ItemStack(Items.FLINT),
                new ItemStack(Items.OAK_PLANKS))
            .missingCells());
  }
}
