package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.api.Journal;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

public final class Handing {

  private Handing() {}

  public static void hand(final ServerPlayerEntity player, final Journal journal) {
    final PlayerInventory inventory = player.getInventory();
    final ItemStack book = new ItemStack(journal.item());
    final int slot = spareSlot(inventory.main, inventory.selectedSlot);
    if (slot < 0) {
      inventory.offerOrDrop(book);
    } else {
      inventory.setStack(slot, book);
    }
    player
        .getServerWorld()
        .playSound(
            null,
            player.getBlockPos(),
            SoundEvents.ITEM_BOOK_PAGE_TURN,
            SoundCategory.PLAYERS,
            1.0F,
            1.0F);
  }

  static int spareSlot(final List<ItemStack> main, final int selected) {
    for (int slot = 0; slot < main.size(); slot++) {
      if (slot != selected && main.get(slot).isEmpty()) {
        return slot;
      }
    }
    return -1;
  }
}
