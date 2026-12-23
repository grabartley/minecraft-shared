package com.grahambartley.shared.menus.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.grahambartley.shared.menus.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.stat.Stats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;

@ExtendWith(MinecraftBootstrapExtension.class)
class ResultSlotTest {

  private final PlayerEntity player = mock(PlayerEntity.class);
  private final List<ItemStack> taken = new ArrayList<>();
  private final SimpleInventory result = new SimpleInventory(1);
  private final ResultSlot slot =
      new ResultSlot(result, 0, 0, 0, player, (who, stack) -> taken.add(stack));

  @Test
  @DisplayName("nothing can be put into a result slot")
  void refusesInsertion() {
    assertFalse(slot.canInsert(new ItemStack(Items.ARROW)));
  }

  @Test
  @DisplayName("taking part of the result counts that many as crafted and reports the take")
  void takingCountsWhatWasTaken() {
    result.setStack(0, new ItemStack(Items.ARROW, 12));
    final ItemStack took = slot.takeStack(5);
    slot.onTakeItem(player, took);
    verify(player).increaseStat(Stats.CRAFTED.getOrCreateStat(Items.ARROW), 5);
    assertEquals(List.of(took), taken);
  }

  @Test
  @DisplayName(
      "a take counts what really left the slot, even when a result inventory gives up the whole stack")
  void takingCountsWhatReallyLeft() {
    final CraftingResultInventory whole = new CraftingResultInventory();
    final ResultSlot resultSlot =
        new ResultSlot(whole, 0, 0, 0, player, (who, stack) -> taken.add(stack));
    whole.setStack(0, new ItemStack(Items.ARROW, 12));
    resultSlot.onTakeItem(player, resultSlot.takeStack(6));
    verify(player).increaseStat(Stats.CRAFTED.getOrCreateStat(Items.ARROW), 12);
  }

  @Test
  @DisplayName("a shift-click counts the difference the transfer moved")
  void quickTransferCountsTheMovedAmount() {
    final ItemStack original = new ItemStack(Items.ARROW, 12);
    slot.onQuickTransfer(new ItemStack(Items.ARROW, 4), original);
    slot.onTakeItem(player, original);
    verify(player).increaseStat(Stats.CRAFTED.getOrCreateStat(Items.ARROW), 8);
  }

  @Test
  @DisplayName("a take with nothing counted records no craft but still reports the take")
  void nothingCountedRecordsNoCraft() {
    final ItemStack stack = new ItemStack(Items.ARROW, 3);
    slot.onTakeItem(player, stack);
    verify(player, never()).increaseStat(eq(Stats.CRAFTED.getOrCreateStat(Items.ARROW)), anyInt());
    assertSame(stack, taken.get(0));
  }

  @Test
  @DisplayName("the count starts again after every take")
  void countResetsAfterEachTake() {
    result.setStack(0, new ItemStack(Items.ARROW, 12));
    slot.onTakeItem(player, slot.takeStack(3));
    slot.onTakeItem(player, slot.takeStack(2));
    final InOrder order = inOrder(player);
    order.verify(player).increaseStat(Stats.CRAFTED.getOrCreateStat(Items.ARROW), 3);
    order.verify(player).increaseStat(Stats.CRAFTED.getOrCreateStat(Items.ARROW), 2);
  }

  @Test
  @DisplayName("the result keeps its own look rather than the slot's dynamic display")
  void disablesDynamicDisplay() {
    assertTrue(slot.disablesDynamicDisplay());
  }
}
