package com.grahambartley.shared.menus.recipe;

import com.grahambartley.shared.menus.api.StationGrid;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public record StationSlots(List<Slot> slots) {

  public static StationSlots of(final ScreenHandler handler, final StationGrid grid) {
    return new StationSlots(
        handler.slots.subList(grid.firstSlot(), grid.firstSlot() + grid.size()));
  }

  public List<ItemStack> stacks() {
    return slots.stream().map(Slot::getStack).toList();
  }

  public int room(final int cell, final ItemStack stack) {
    final Slot slot = slots.get(cell);
    return slot.canInsert(stack) ? slot.getMaxItemCount(stack) : 0;
  }

  public boolean canEmpty(final PlayerEntity player) {
    return slots.stream().allMatch(slot -> !slot.hasStack() || slot.canTakeItems(player));
  }
}
