package com.grahambartley.shared.menus.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.grahambartley.shared.menus.TestStation;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StationSlotsTest {

  private final TestStation station = new TestStation();
  private final StationSlots grid = StationSlots.of(station, TestStation.GRID);

  @Test
  void holdsOnlyTheSlotsOfTheGrid() {
    station.items.setStack(0, new ItemStack(Items.DIAMOND));
    station.items.setStack(2, new ItemStack(Items.STICK, 4));
    assertEquals(List.of(0, 4), grid.stacks().stream().map(ItemStack::getCount).toList());
  }

  @Test
  void roomIsWhatTheSlotTakes() {
    assertEquals(64, grid.room(0, new ItemStack(Items.STICK)));
    assertEquals(16, grid.room(0, new ItemStack(Items.ENDER_PEARL)));
    final Slot locked = new LockedSlot(new SimpleInventory(1));
    assertEquals(0, new StationSlots(List.of(locked)).room(0, new ItemStack(Items.STICK)));
  }

  @Test
  void cannotBeEmptiedWhileASlotHoldsOnToItsItem() {
    final PlayerEntity player = mock(PlayerEntity.class);
    station.items.setStack(1, new ItemStack(Items.STICK));
    assertTrue(grid.canEmpty(player));

    final Slot locked = new LockedSlot(new SimpleInventory(new ItemStack(Items.STICK)));
    assertFalse(new StationSlots(List.of(locked)).canEmpty(player));
    assertTrue(new StationSlots(List.of(new LockedSlot(new SimpleInventory(1)))).canEmpty(player));
  }

  private static final class LockedSlot extends Slot {

    private LockedSlot(final SimpleInventory inventory) {
      super(inventory, 0, 0, 0);
    }

    @Override
    public boolean canInsert(final ItemStack stack) {
      return false;
    }

    @Override
    public boolean canTakeItems(final PlayerEntity player) {
      return false;
    }
  }
}
