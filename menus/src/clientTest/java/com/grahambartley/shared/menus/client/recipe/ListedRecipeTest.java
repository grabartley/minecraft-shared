package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.making;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static com.grahambartley.shared.menus.TestRecipes.stacks;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.recipe.Stock;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ListedRecipeTest {

  private static final StationRecipe TORCH =
      making(Items.TORCH, need(1, Items.COAL), need(1, Items.STICK));
  private static final Stock STICKS = Stock.of(stacks(new ItemStack(Items.STICK, 5)));

  private static ListedRecipe on(final int width, final Stock stock) {
    return ListedRecipe.of(TORCH, new StationGrid(0, width, 1), stock, (cell, stack) -> 64);
  }

  @Test
  void knowsWhichCellsLackItems() {
    final ListedRecipe listed = on(3, STICKS);
    assertEquals(List.of(0), listed.missing());
    assertFalse(listed.canMake());
    assertTrue(listed.fits());
  }

  @Test
  void canBeMadeWithEveryItem() {
    assertTrue(
        on(2, Stock.of(stacks(new ItemStack(Items.STICK), new ItemStack(Items.COAL)))).canMake());
  }

  @Test
  void aRecipeTooBigForTheGridCannotBeMade() {
    final ListedRecipe listed = on(1, STICKS);
    assertFalse(listed.fits());
    assertFalse(listed.canMake());
    assertEquals(TORCH.ingredients(), listed.cells());
  }
}
