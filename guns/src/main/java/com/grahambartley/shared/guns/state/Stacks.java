package com.grahambartley.shared.guns.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.item.ItemStack;

public final class Stacks {

  private Stacks() {}

  public static boolean same(final List<ItemStack> first, final List<ItemStack> second) {
    if (first.size() != second.size()) {
      return false;
    }
    for (int index = 0; index < first.size(); index++) {
      if (!ItemStack.areEqual(first.get(index), second.get(index))) {
        return false;
      }
    }
    return true;
  }

  public static boolean same(
      final Map<String, ItemStack> first, final Map<String, ItemStack> second) {
    if (!first.keySet().equals(second.keySet())) {
      return false;
    }
    return first.entrySet().stream()
        .allMatch(entry -> ItemStack.areEqual(entry.getValue(), second.get(entry.getKey())));
  }

  public static int hash(final List<ItemStack> stacks) {
    int hash = 1;
    for (final ItemStack stack : stacks) {
      hash = hash * 31 + ItemStack.hashCode(stack) * 31 + stack.getCount();
    }
    return hash;
  }

  public static int hash(final Map<String, ItemStack> stacks) {
    int hash = 0;
    for (final Map.Entry<String, ItemStack> entry : stacks.entrySet()) {
      hash += Objects.hashCode(entry.getKey()) ^ ItemStack.hashCode(entry.getValue());
    }
    return hash;
  }

  public static List<ItemStack> copies(final List<ItemStack> stacks) {
    final List<ItemStack> copies = new ArrayList<>();
    stacks.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).forEach(copies::add);
    return List.copyOf(copies);
  }

  public static int count(final List<ItemStack> stacks) {
    return stacks.stream().mapToInt(ItemStack::getCount).sum();
  }

  public static List<ItemStack> pushed(final List<ItemStack> stacks, final ItemStack round) {
    final List<ItemStack> next = new ArrayList<>(copies(stacks));
    int left = round.getCount();
    if (!next.isEmpty() && ItemStack.areItemsAndComponentsEqual(next.getLast(), round)) {
      final ItemStack top = next.getLast();
      final int merged = Math.clamp(top.getMaxCount() - top.getCount(), 0, left);
      top.increment(merged);
      left -= merged;
    }
    if (left > 0) {
      next.add(round.copyWithCount(left));
    }
    return List.copyOf(next);
  }

  public static List<ItemStack> popped(final List<ItemStack> stacks) {
    final List<ItemStack> next = new ArrayList<>(copies(stacks));
    if (next.isEmpty()) {
      return List.of();
    }
    next.getLast().decrement(1);
    if (next.getLast().isEmpty()) {
      next.removeLast();
    }
    return List.copyOf(next);
  }

  public static List<ItemStack> topmost(final List<ItemStack> stacks, final int most) {
    return split(stacks, most, true);
  }

  public static List<ItemStack> beneath(final List<ItemStack> stacks, final int most) {
    return split(stacks, most, false);
  }

  private static List<ItemStack> split(
      final List<ItemStack> stacks, final int most, final boolean top) {
    final List<ItemStack> parts = new ArrayList<>();
    int room = Math.max(0, most);
    for (final ItemStack stack : stacks.reversed()) {
      final int kept = Math.min(room, stack.getCount());
      room -= kept;
      parts.add(stack.copyWithCount(top ? kept : stack.getCount() - kept));
    }
    return copies(parts.reversed());
  }

  public static ItemStack top(final List<ItemStack> stacks) {
    return stacks.isEmpty() ? ItemStack.EMPTY : stacks.getLast().copyWithCount(1);
  }
}
