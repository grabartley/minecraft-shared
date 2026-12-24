package com.grahambartley.shared.menus.recipe;

import net.minecraft.item.ItemStack;

@FunctionalInterface
public interface CellRoom {

  int most(int cell, ItemStack stack);
}
