package com.grahambartley.shared.menus.client.list;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

public final class ListScroll {

  private final ListGeometry geometry;
  private List<ItemStack> followed = List.of();
  private double amount;
  private boolean held;
  private double grip;

  public ListScroll(final ListGeometry geometry) {
    this.geometry = geometry;
  }

  public double amount() {
    return amount;
  }

  public void follow(final List<ItemStack> choices) {
    if (sameItems(followed, choices)) {
      return;
    }
    followed = choices.stream().map(ItemStack::copy).toList();
    amount = 0;
    held = false;
  }

  public boolean wheel(final int count, final double notches) {
    final int hidden = geometry.hiddenRows(count);
    if (hidden == 0) {
      return false;
    }
    amount = MathHelper.clamp(amount - notches / hidden, 0.0, 1.0);
    return true;
  }

  public boolean grab(final int count, final double y) {
    held = geometry.hiddenRows(count) > 0;
    grip = geometry.gripAt(amount, y);
    return drag(count, y);
  }

  public boolean drag(final int count, final double y) {
    if (!held || geometry.hiddenRows(count) == 0) {
      return false;
    }
    amount = geometry.amountForDrag(y, grip);
    return true;
  }

  public void release() {
    held = false;
  }

  private static boolean sameItems(final List<ItemStack> before, final List<ItemStack> after) {
    if (before.size() != after.size()) {
      return false;
    }
    for (int index = 0; index < before.size(); index++) {
      if (!ItemStack.areItemsAndComponentsEqual(before.get(index), after.get(index))) {
        return false;
      }
    }
    return true;
  }
}
