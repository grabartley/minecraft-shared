package com.grahambartley.shared.guns.control;

import net.minecraft.item.Item;

final class HeldSlot {

  private int slot = -1;
  private Item item;

  boolean changed(final int slot, final Item item) {
    if (slot == this.slot && item == this.item) {
      return false;
    }
    this.slot = slot;
    this.item = item;
    return true;
  }

  void forget() {
    slot = -1;
    item = null;
  }
}
