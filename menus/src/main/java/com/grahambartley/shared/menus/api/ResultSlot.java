package com.grahambartley.shared.menus.api;

import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public final class ResultSlot extends Slot {

  private final PlayerEntity player;
  private final BiConsumer<PlayerEntity, ItemStack> onTaken;
  private int crafted;

  public ResultSlot(
      final Inventory inventory,
      final int index,
      final int x,
      final int y,
      final PlayerEntity player,
      final BiConsumer<PlayerEntity, ItemStack> onTaken) {
    super(inventory, index, x, y);
    this.player = Objects.requireNonNull(player, "player");
    this.onTaken = Objects.requireNonNull(onTaken, "onTaken");
  }

  @Override
  public boolean canInsert(final ItemStack stack) {
    return false;
  }

  @Override
  public ItemStack takeStack(final int count) {
    final ItemStack taken = super.takeStack(count);
    crafted += taken.getCount();
    return taken;
  }

  @Override
  protected void onCrafted(final ItemStack stack, final int count) {
    crafted += count;
    onCrafted(stack);
  }

  @Override
  protected void onTake(final int count) {
    crafted += count;
  }

  @Override
  protected void onCrafted(final ItemStack stack) {
    if (crafted > 0) {
      stack.onCraftByPlayer(player.getWorld(), player, crafted);
    }
    crafted = 0;
  }

  @Override
  public void onTakeItem(final PlayerEntity taker, final ItemStack stack) {
    onCrafted(stack);
    onTaken.accept(taker, stack);
  }

  @Override
  public boolean disablesDynamicDisplay() {
    return true;
  }
}
