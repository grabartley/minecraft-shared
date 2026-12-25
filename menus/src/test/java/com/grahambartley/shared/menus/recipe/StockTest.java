package com.grahambartley.shared.menus.recipe;

import static com.grahambartley.shared.menus.TestRecipes.described;
import static com.grahambartley.shared.menus.TestRecipes.stacks;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StockTest {

  @Test
  void addsUpStacksOfTheSameItem() {
    final Stock stock =
        Stock.of(
            stacks(
                new ItemStack(Items.STICK, 3),
                ItemStack.EMPTY,
                new ItemStack(Items.FLINT, 2),
                new ItemStack(Items.STICK, 64)));
    assertEquals(List.of("1 minecraft:stick", "1 minecraft:flint"), described(stock.kinds()));
    assertEquals(List.of(67, 2), stock.counts());
  }

  @Test
  void keepsItemsThePlayerWouldNotWantUsedUpAfterThePlainOnes() {
    final ItemStack worn = new ItemStack(Items.BOW);
    worn.setDamage(5);
    final ItemStack named = new ItemStack(Items.STICK);
    named.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Twig"));
    final Stock stock = Stock.of(stacks(worn, named, new ItemStack(Items.STICK, 4)));
    assertEquals(1, stock.plainKinds());
    assertEquals(
        List.of("1 minecraft:stick", "1 minecraft:bow", "1 minecraft:stick"),
        described(stock.kinds()));
    assertEquals(List.of(4, 1, 1), stock.counts());
  }
}
