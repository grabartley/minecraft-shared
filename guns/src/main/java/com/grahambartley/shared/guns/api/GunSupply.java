package com.grahambartley.shared.guns.api;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.item.ItemStack;

public interface GunSupply {

  boolean has(Predicate<ItemStack> wanted);

  Optional<ItemStack> take(Predicate<ItemStack> wanted);

  Optional<ItemStack> takeFullest(Predicate<ItemStack> wanted, ToIntFunction<ItemStack> fullness);

  void give(ItemStack stack);

  default boolean free() {
    return false;
  }
}
