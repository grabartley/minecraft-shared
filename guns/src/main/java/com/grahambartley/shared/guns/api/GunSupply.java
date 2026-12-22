package com.grahambartley.shared.guns.api;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.item.ItemStack;

public interface GunSupply {

  boolean has(Predicate<ItemStack> wanted);

  Optional<ItemStack> take(Predicate<ItemStack> wanted);

  void give(ItemStack stack);

  default boolean free() {
    return false;
  }
}
