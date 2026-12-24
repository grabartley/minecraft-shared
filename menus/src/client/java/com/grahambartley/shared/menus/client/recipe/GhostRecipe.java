package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.recipe.StationSlots;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

final class GhostRecipe {

  private static final int ITEM = 16;
  private static final int MISSING_SHADE = 0x30FF0000;
  private static final int FADE = 0x30FFFFFF;

  private final StationSlots grid;
  private final IngredientTurns turns;
  private List<StationIngredient> cells = List.of();

  GhostRecipe(final StationSlots grid, final IngredientTurns turns) {
    this.grid = grid;
    this.turns = turns;
  }

  void show(final List<StationIngredient> ghosts) {
    cells = List.copyOf(ghosts);
  }

  void clear() {
    cells = List.of();
  }

  boolean isGridSlot(final Slot slot) {
    return grid.slots().contains(slot);
  }

  Optional<ItemStack> in(final Slot slot) {
    final int cell = grid.slots().indexOf(slot);
    if (cell < 0 || cell >= cells.size() || cells.get(cell).isNone() || slot.hasStack()) {
      return Optional.empty();
    }
    return Optional.of(turns.shown(cells.get(cell))).filter(stack -> !stack.isEmpty());
  }

  void draw(
      final DrawContext context,
      final TextRenderer text,
      final int stationLeft,
      final int stationTop) {
    for (final Slot slot : grid.slots()) {
      in(slot)
          .ifPresent(
              ghost -> {
                final int x = stationLeft + slot.x;
                final int y = stationTop + slot.y;
                context.fill(x, y, x + ITEM, y + ITEM, MISSING_SHADE);
                context.drawItemWithoutEntity(ghost, x, y);
                context.fill(
                    RenderLayer.getGuiGhostRecipeOverlay(), x, y, x + ITEM, y + ITEM, FADE);
                context.drawItemInSlot(text, ghost, x, y);
              });
    }
  }
}
