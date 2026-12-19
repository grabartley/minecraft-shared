package com.grahambartley.shared.gametest;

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
    ItemStack left = stack.copy();
    player.getInventory().insertStack(left);
    return left.isEmpty();
  }

  public static void fillInventory(ServerPlayerEntity player) {
    for (int slot = 0; slot < player.getInventory().main.size(); slot++) {
      player.getInventory().main.set(slot, new ItemStack(Items.STONE, Items.STONE.getMaxCount()));
    }
  }
}
