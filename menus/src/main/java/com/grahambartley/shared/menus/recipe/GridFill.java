package com.grahambartley.shared.menus.recipe;

import com.grahambartley.shared.menus.api.StationIngredient;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;

public record GridFill(List<ItemStack> inventory, List<ItemStack> grid) {

  public static Optional<GridFill> plan(
      final List<ItemStack> inventory,
      final List<ItemStack> grid,
      final List<StationIngredient> cells,
      final RecipeFit.CellRoom room,
      final boolean asManyAsFit) {
    final List<ItemStack> held = copies(inventory);
    for (final ItemStack returning : copies(grid)) {
      if (!giveBack(held, returning)) {
        return Optional.empty();
      }
    }
    final RecipeFit fit = new RecipeFit(cells, Stock.of(held), room);
    return fit.filled(asManyAsFit ? Math.max(1, fit.mostSets()) : 1)
        .map(
            filled -> {
              filled.forEach(stack -> take(held, stack));
              return new GridFill(held, filled);
            });
  }

  private static List<ItemStack> copies(final List<ItemStack> stacks) {
    return new ArrayList<>(stacks.stream().map(ItemStack::copy).toList());
  }

  private static boolean giveBack(final List<ItemStack> held, final ItemStack returning) {
    for (final ItemStack stack : held) {
      if (!stack.isEmpty() && ItemStack.areItemsAndComponentsEqual(stack, returning)) {
        final int moved =
            Math.clamp(stack.getMaxCount() - stack.getCount(), 0, returning.getCount());
        stack.increment(moved);
        returning.decrement(moved);
      }
    }
    for (int slot = 0; slot < held.size() && !returning.isEmpty(); slot++) {
      if (held.get(slot).isEmpty()) {
        held.set(slot, returning.split(returning.getMaxCount()));
      }
    }
    return returning.isEmpty();
  }

  private static void take(final List<ItemStack> held, final ItemStack wanted) {
    int left = wanted.getCount();
    for (final ItemStack stack : held) {
      if (left > 0 && ItemStack.areItemsAndComponentsEqual(stack, wanted)) {
        final int taken = Math.min(left, stack.getCount());
        stack.decrement(taken);
        left -= taken;
      }
    }
  }
}
