package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunSupplyTest {

  @Test
  @DisplayName("a supply costs its holder unless it says it is free")
  void notFreeByDefault() {
    final GunSupply supply =
        new GunSupply() {
          @Override
          public boolean has(final Predicate<ItemStack> wanted) {
            return false;
          }

          @Override
          public Optional<ItemStack> take(final Predicate<ItemStack> wanted) {
            return Optional.empty();
          }

          @Override
          public Optional<ItemStack> takeFullest(
              final Predicate<ItemStack> wanted, final ToIntFunction<ItemStack> fullness) {
            return Optional.empty();
          }

          @Override
          public void give(final ItemStack stack) {}
        };
    assertFalse(supply.free());
  }
}
