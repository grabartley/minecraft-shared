package com.grahambartley.shared.menus.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;

public record Stock(List<ItemStack> kinds, List<Integer> counts) {

  public static Stock of(final Iterable<ItemStack> stacks) {
    final List<ItemStack> kinds = new ArrayList<>();
    final List<Integer> counts = new ArrayList<>();
    for (final ItemStack stack : stacks) {
      if (!usable(stack)) {
        continue;
      }
      int kind = 0;
      while (kind < kinds.size() && !ItemStack.areItemsAndComponentsEqual(kinds.get(kind), stack)) {
        kind++;
      }
      if (kind == kinds.size()) {
        kinds.add(stack.copyWithCount(1));
        counts.add(0);
      }
      counts.set(kind, counts.get(kind) + stack.getCount());
    }
    return new Stock(List.copyOf(kinds), List.copyOf(counts));
  }

  private static boolean usable(final ItemStack stack) {
    return !stack.isEmpty()
        && !stack.isDamaged()
        && !stack.hasEnchantments()
        && !stack.contains(DataComponentTypes.CUSTOM_NAME);
  }
}
