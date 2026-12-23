package com.grahambartley.shared.menus.api;

import java.util.List;
import net.minecraft.item.ItemStack;

@FunctionalInterface
public interface StoreRoom {

  int roomFor(List<ItemStack> held, ItemStack incoming);
}
