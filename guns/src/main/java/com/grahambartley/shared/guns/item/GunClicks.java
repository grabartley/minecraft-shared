package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.reload.Charging;
import com.grahambartley.shared.guns.reload.HandLoading;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.ClickType;

public final class GunClicks {

  private GunClicks() {}

  public static boolean click(
      final PlayerEntity player,
      final ItemStack gun,
      final ItemStack cursor,
      final Slot slot,
      final ClickType click,
      final StackReference cursorReference) {
    if (cursor.isEmpty() || !slot.canTakePartial(player)) {
      return false;
    }
    if (click == ClickType.RIGHT
        && (Charging.fill(player, gun, cursor) || HandLoading.fill(player, gun, cursor))) {
      return true;
    }
    return ModDrops.drop(player, gun, cursor, cursorReference);
  }
}
