package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.recipe.CellRoom;
import com.grahambartley.shared.menus.recipe.RecipeFit;
import com.grahambartley.shared.menus.recipe.Stock;
import java.util.List;
import java.util.stream.IntStream;

record ListedRecipe(
    StationRecipe recipe, List<StationIngredient> cells, List<Integer> missing, boolean fits) {

  static ListedRecipe of(
      final StationRecipe recipe, final StationGrid grid, final Stock stock, final CellRoom room) {
    return recipe
        .placedOn(grid)
        .map(
            cells ->
                new ListedRecipe(
                    recipe, cells, new RecipeFit(cells, stock, room).missingCells(), true))
        .orElseGet(
            () -> {
              final List<StationIngredient> needed = recipe.ingredients();
              return new ListedRecipe(
                  recipe, needed, IntStream.range(0, needed.size()).boxed().toList(), false);
            });
  }

  boolean canMake() {
    return missing.isEmpty();
  }
}
