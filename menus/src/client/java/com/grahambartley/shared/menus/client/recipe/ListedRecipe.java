package com.grahambartley.shared.menus.client.recipe;

import com.google.common.base.Suppliers;
import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.recipe.CellRoom;
import com.grahambartley.shared.menus.recipe.RecipeFit;
import com.grahambartley.shared.menus.recipe.Stock;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

record ListedRecipe(
    StationRecipe recipe,
    List<StationIngredient> cells,
    boolean fits,
    boolean canMake,
    Supplier<List<Integer>> missingCells) {

  static ListedRecipe of(
      final StationRecipe recipe, final StationGrid grid, final Stock stock, final CellRoom room) {
    return recipe
        .placedOn(grid)
        .map(
            cells -> {
              final RecipeFit fit = new RecipeFit(cells, stock, room);
              return new ListedRecipe(
                  recipe,
                  cells,
                  true,
                  fit.filled(1).isPresent(),
                  Suppliers.memoize(fit::missingCells));
            })
        .orElseGet(
            () -> {
              final List<StationIngredient> needed = recipe.ingredients();
              final List<Integer> all = IntStream.range(0, needed.size()).boxed().toList();
              return new ListedRecipe(recipe, needed, false, false, () -> all);
            });
  }

  List<Integer> missing() {
    return missingCells.get();
  }
}
