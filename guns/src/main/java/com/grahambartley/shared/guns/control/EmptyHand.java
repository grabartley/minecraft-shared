package com.grahambartley.shared.guns.control;

import java.util.function.Supplier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;

public final class EmptyHand {

  private EmptyHand() {}

  public static ActionResult use(final PlayerEntity player, final Supplier<ActionResult> action) {
    final PlayerInventory inventory = player.getInventory();
    final int slot = inventory.selectedSlot;
    final ItemStack held = inventory.main.get(slot);
    inventory.main.set(slot, ItemStack.EMPTY);
    try {
      return action.get();
    } finally {
      final ItemStack left = inventory.main.get(slot);
      inventory.main.set(slot, held);
      if (!left.isEmpty()) {
        inventory.offerOrDrop(left);
      }
    }
  }
}
