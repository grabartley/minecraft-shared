package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.menus.recipe.CellRoom;
import com.grahambartley.shared.menus.recipe.RecipeFit;
import com.grahambartley.shared.menus.recipe.Stock;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

record ListedRecipe(
    StationRecipe recipe, List<StationIngredient> cells, Optional<RecipeFit> fit, boolean canMake) {

  static ListedRecipe of(
      final StationRecipe recipe, final StationGrid grid, final Stock stock, final CellRoom room) {
    return recipe
        .placedOn(grid)
        .map(
            cells -> {
              final RecipeFit fit = new RecipeFit(cells, stock, room);
              return new ListedRecipe(recipe, cells, Optional.of(fit), fit.filled(1).isPresent());
            })
        .orElseGet(() -> new ListedRecipe(recipe, recipe.ingredients(), Optional.empty(), false));
  }

  List<Integer> missing() {
    return fit.map(RecipeFit::missingCells)
        .orElseGet(() -> IntStream.range(0, cells.size()).boxed().toList());
  }

  boolean fits() {
    return fit.isPresent();
  }
}
