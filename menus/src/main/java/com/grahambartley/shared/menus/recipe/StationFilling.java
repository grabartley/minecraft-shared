package com.grahambartley.shared.menus.recipe;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class StationFilling {

  private StationFilling() {}

  public static boolean fill(
      final ServerPlayerEntity player, final Identifier recipe, final boolean asManyAsFit) {
    if (!(player.currentScreenHandler instanceof RecipeStation station)
        || player.isSpectator()
        || !player.currentScreenHandler.canUse(player)) {
      return false;
    }
    final StationSlots grid = StationSlots.of(player.currentScreenHandler, station.stationGrid());
    if (!grid.canEmpty(player)) {
      return false;
    }
    final Optional<GridFill> plan =
        station.stationRecipes().stream()
            .filter(listed -> listed.id().equals(recipe))
            .findFirst()
            .flatMap(listed -> plan(player.getInventory(), grid, station, listed, asManyAsFit));
    plan.ifPresent(fill -> apply(player.getInventory(), grid, fill));
    return plan.isPresent();
  }

  private static Optional<GridFill> plan(
      final PlayerInventory inventory,
      final StationSlots grid,
      final RecipeStation station,
      final StationRecipe recipe,
      final boolean asManyAsFit) {
    return recipe
        .placedOn(station.stationGrid())
        .flatMap(
            cells -> GridFill.plan(inventory.main, grid.stacks(), cells, grid::room, asManyAsFit));
  }

  private static void apply(
      final PlayerInventory inventory, final StationSlots grid, final GridFill fill) {
    final List<ItemStack> held = fill.inventory();
    for (int slot = 0; slot < held.size(); slot++) {
      if (!ItemStack.areEqual(inventory.main.get(slot), held.get(slot))) {
        inventory.main.set(slot, held.get(slot));
      }
    }
    inventory.markDirty();
    for (int cell = 0; cell < fill.grid().size(); cell++) {
      if (!ItemStack.areEqual(grid.stacks().get(cell), fill.grid().get(cell))) {
        grid.slots().get(cell).setStack(fill.grid().get(cell));
      }
    }
  }
}
