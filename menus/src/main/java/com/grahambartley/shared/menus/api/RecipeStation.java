package com.grahambartley.shared.menus.api;

import com.grahambartley.shared.menus.recipe.StationFilling;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public interface RecipeStation {

  Identifier stationId();

  StationGrid stationGrid();

  List<StationRecipe> stationRecipes();

  default void recipeFilled(final ServerPlayerEntity player, final StationRecipe recipe) {}

  static boolean fill(
      final ServerPlayerEntity player, final Identifier recipe, final boolean asManyAsFit) {
    return StationFilling.fill(player, recipe, asManyAsFit);
  }
}
