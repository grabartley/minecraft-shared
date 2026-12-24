package com.grahambartley.shared.menus.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;

public record Stock(List<ItemStack> kinds, List<Integer> counts, int plainKinds) {

  public static Stock of(final List<ItemStack> stacks) {
    final List<ItemStack> kinds = new ArrayList<>();
    final List<Integer> counts = new ArrayList<>();
    stacks.stream().filter(Stock::isPlain).forEach(stack -> add(kinds, counts, stack));
    final int plainKinds = kinds.size();
    stacks.stream()
        .filter(stack -> !stack.isEmpty() && !isPlain(stack))
        .forEach(stack -> add(kinds, counts, stack));
    return new Stock(List.copyOf(kinds), List.copyOf(counts), plainKinds);
  }

  private static void add(
      final List<ItemStack> kinds, final List<Integer> counts, final ItemStack stack) {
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

  private static boolean isPlain(final ItemStack stack) {
    return !stack.isEmpty()
        && !stack.isDamaged()
        && !stack.hasEnchantments()
        && !stack.contains(DataComponentTypes.CUSTOM_NAME);
  }
}
