package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

public final class SwapMovement {

  private SwapMovement() {}

  public static boolean plays(final LivingEntity holder, final ItemStack used) {
    return !(used.getItem() instanceof GunItem) && !GunHolds.is(holder, GunHolds.Hold.CLEAN);
  }
}
