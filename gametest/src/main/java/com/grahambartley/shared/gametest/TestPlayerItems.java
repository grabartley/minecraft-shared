package com.grahambartley.shared.gametest;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class TestPlayerItems {

  private TestPlayerItems() {}

  public static void hold(ServerPlayerEntity player, ItemStack mainHand) {
    player.setStackInHand(Hand.MAIN_HAND, mainHand);
  }

  public static void hold(ServerPlayerEntity player, ItemStack mainHand, ItemStack offHand) {
    player.setStackInHand(Hand.MAIN_HAND, mainHand);
    player.setStackInHand(Hand.OFF_HAND, offHand);
  }

  public static boolean give(ServerPlayerEntity player, ItemStack stack) {
    int before = countOf(player.getInventory(), stack);
    player.getInventory().insertStack(stack.copy());
    return countOf(player.getInventory(), stack) - before == stack.getCount();
  }

  private static int countOf(PlayerInventory inventory, ItemStack stack) {
    int count = 0;
    for (int slot = 0; slot < inventory.size(); slot++) {
      ItemStack held = inventory.getStack(slot);
      if (ItemStack.areItemsAndComponentsEqual(held, stack)) {
        count += held.getCount();
      }
    }
    return count;
  }

  public static void fillInventory(ServerPlayerEntity player) {
    for (int slot = 0; slot < player.getInventory().main.size(); slot++) {
      player.getInventory().main.set(slot, new ItemStack(Items.STONE, Items.STONE.getMaxCount()));
    }
  }
}
