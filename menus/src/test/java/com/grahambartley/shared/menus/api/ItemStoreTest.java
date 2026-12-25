package com.grahambartley.shared.menus.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Unit;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedConstruction;

@ExtendWith(MinecraftBootstrapExtension.class)
class ItemStoreTest {

  private static final int CAPACITY = 80;

  private final ItemStore store =
      new ItemStore(
          (held, incoming) ->
              incoming.isOf(Items.DIRT)
                  ? 0
                  : CAPACITY - held.stream().mapToInt(ItemStack::getCount).sum());
  private final ItemStack bag = new ItemStack(Items.LEATHER);
  private final PlayerEntity player = mock(PlayerEntity.class);
  private final SimpleInventory inventory = new SimpleInventory(1);
  private final Slot slot = new Slot(inventory, 0, 0, 0);
  private ItemStack cursor = ItemStack.EMPTY;
  private final StackReference cursorReference =
      new StackReference() {
        @Override
        public ItemStack get() {
          return cursor;
        }

        @Override
        public boolean set(final ItemStack stack) {
          cursor = stack;
          return true;
        }
      };

  @BeforeEach
  void placePlayer() {
    final World world = mock(World.class);
    when(world.getRandom()).thenReturn(Random.create(1L));
    when(player.getWorld()).thenReturn(world);
  }

  @Test
  @DisplayName("putting moves what fits, leaves the rest and fills stacks to their usual size")
  void putMovesWhatFits() {
    final ItemStack first = new ItemStack(Items.ARROW, 50);
    final ItemStack second = new ItemStack(Items.ARROW, 50);
    assertEquals(50, store.put(bag, first));
    assertEquals(30, store.put(bag, second));
    assertTrue(first.isEmpty());
    assertEquals(20, second.getCount());
    assertEquals(List.of(16, 64), counts());
  }

  @Test
  @DisplayName("items with different components keep separate stacks")
  void componentsStayApart() {
    final ItemStack named = new ItemStack(Items.ARROW, 5);
    named.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Marked"));
    store.put(bag, new ItemStack(Items.ARROW, 5));
    store.put(bag, named);
    assertEquals(List.of(5, 5), counts());
  }

  @Test
  @DisplayName("a stack the rule refuses, an empty stack and a shulker box never fit")
  void refusals() {
    assertEquals(0, store.room(bag, new ItemStack(Items.DIRT, 5)));
    assertEquals(0, store.room(bag, ItemStack.EMPTY));
    assertEquals(0, store.room(bag, new ItemStack(Items.SHULKER_BOX)));
    assertEquals(0, store.put(bag, new ItemStack(Items.DIRT, 5)));
    assertTrue(ItemStore.contents(bag).isEmpty());
  }

  @Test
  @DisplayName("room is never below zero or above the stack's own count")
  void roomIsBounded() {
    final ItemStore negative = new ItemStore((held, incoming) -> -3);
    assertEquals(0, negative.room(bag, new ItemStack(Items.ARROW, 5)));
    assertEquals(5, store.room(bag, new ItemStack(Items.ARROW, 5)));
  }

  @Test
  @DisplayName("taking finds the newest match, takes at most what was asked and keeps the rest")
  void takeKeepsTheRest() {
    store.put(bag, new ItemStack(Items.ARROW, 10));
    store.put(bag, new ItemStack(Items.STICK, 4));
    final ItemStack taken = ItemStore.take(bag, held -> held.isOf(Items.ARROW), 3).orElseThrow();
    assertEquals(3, taken.getCount());
    assertEquals(List.of(4, 7), counts());
    assertTrue(ItemStore.take(bag, held -> held.isOf(Items.BONE), 3).isEmpty());
    assertTrue(ItemStore.take(bag, held -> true, 0).isEmpty());
    assertEquals(List.of(4, 7), counts());
  }

  @Test
  @DisplayName("changing the contents a mod reads does not change the item")
  void contentsAreCopies() {
    store.put(bag, new ItemStack(Items.ARROW, 10));
    ItemStore.contents(bag).getFirst().setCount(1);
    assertEquals(List.of(10), counts());
  }

  @Test
  @DisplayName("the tooltip picture shows only while something is held")
  void tooltip() {
    assertTrue(ItemStore.tooltip(bag).isEmpty());
    store.put(bag, new ItemStack(Items.ARROW));
    assertTrue(ItemStore.tooltip(bag).isPresent());
    ItemStore.take(bag, held -> true, 1);
    assertTrue(ItemStore.tooltip(bag).isEmpty());
  }

  @Test
  @DisplayName("right-clicking a slot takes what fits out of it, then an empty slot takes it back")
  void clickOnSlot() {
    store.put(bag, new ItemStack(Items.ARROW, 60));
    inventory.setStack(0, new ItemStack(Items.STICK, 30));
    assertTrue(store.clickOnSlot(bag, slot, ClickType.RIGHT, player));
    assertEquals(10, inventory.getStack(0).getCount());
    assertEquals(List.of(20, 60), counts());
    verify(player).playSound(eq(SoundEvents.ITEM_BUNDLE_INSERT), anyFloat(), anyFloat());
    inventory.setStack(0, ItemStack.EMPTY);
    assertTrue(store.clickOnSlot(bag, slot, ClickType.RIGHT, player));
    assertTrue(inventory.getStack(0).isOf(Items.STICK));
    assertEquals(20, inventory.getStack(0).getCount());
    assertEquals(List.of(60), counts());
  }

  @Test
  @DisplayName("a slot that refuses an item leaves it in the store, without a sound")
  void refusingSlotLosesNothing() {
    store.put(bag, new ItemStack(Items.ARROW, 7));
    final Slot refusing =
        new Slot(inventory, 0, 0, 0) {
          @Override
          public boolean canInsert(final ItemStack stack) {
            return false;
          }
        };
    assertTrue(store.clickOnSlot(bag, refusing, ClickType.RIGHT, player));
    assertEquals(List.of(7), counts());
    assertTrue(inventory.isEmpty());
    verify(player, never()).playSound(any(), anyFloat(), anyFloat());
  }

  @Test
  @DisplayName(
      "right-clicking with a stack on the cursor puts it in, and with nothing takes it out")
  void clickWithCursor() {
    cursor = new ItemStack(Items.ARROW, 12);
    assertTrue(store.clickWithCursor(bag, cursor, slot, ClickType.RIGHT, player, cursorReference));
    assertTrue(cursor.isEmpty());
    assertEquals(List.of(12), counts());
    assertTrue(
        store.clickWithCursor(
            bag, ItemStack.EMPTY, slot, ClickType.RIGHT, player, cursorReference));
    assertEquals(12, cursor.getCount());
    assertTrue(ItemStore.contents(bag).isEmpty());
  }

  @Test
  @DisplayName("left clicks are left to vanilla")
  void leftClicksPass() {
    inventory.setStack(0, new ItemStack(Items.ARROW, 5));
    assertFalse(store.clickOnSlot(bag, slot, ClickType.LEFT, player));
    assertFalse(
        store.clickWithCursor(
            bag, new ItemStack(Items.ARROW), slot, ClickType.LEFT, player, cursorReference));
    assertTrue(ItemStore.contents(bag).isEmpty());
  }

  @Test
  @DisplayName("a stack that is topped up becomes the newest")
  void toppedUpIsNewest() {
    store.put(bag, new ItemStack(Items.ARROW, 10));
    store.put(bag, new ItemStack(Items.STICK, 4));
    store.put(bag, new ItemStack(Items.ARROW, 1));
    assertEquals(List.of(11, 4), counts());
    assertEquals(11, ItemStore.take(bag, held -> true, 64).orElseThrow().getCount());
  }

  @Test
  @DisplayName("a stack of stores takes nothing in and gives nothing out")
  void stackedStoresAreLeftAlone() {
    store.put(bag, new ItemStack(Items.ARROW, 5));
    bag.setCount(2);
    final ItemStack incoming = new ItemStack(Items.ARROW, 5);
    assertEquals(0, store.put(bag, incoming));
    assertEquals(5, incoming.getCount());
    assertTrue(ItemStore.take(bag, held -> true, 5).isEmpty());
    assertEquals(List.of(5), counts());
  }

  @Test
  @DisplayName("an emptied store matches one that never held anything")
  void emptiedMatchesNew() {
    store.put(bag, new ItemStack(Items.ARROW, 5));
    ItemStore.take(bag, held -> true, 5);
    assertTrue(ItemStack.areItemsAndComponentsEqual(bag, new ItemStack(Items.LEATHER)));
  }

  @Test
  @DisplayName("a store with its tooltip hidden shows no picture")
  void hiddenTooltip() {
    store.put(bag, new ItemStack(Items.ARROW));
    bag.set(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
    assertTrue(ItemStore.tooltip(bag).isEmpty());
    bag.remove(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP);
    bag.set(DataComponentTypes.HIDE_TOOLTIP, Unit.INSTANCE);
    assertTrue(ItemStore.tooltip(bag).isEmpty());
  }

  @Test
  @DisplayName("a rule cannot change the stack it is asked about")
  void theRuleGetsACopy() {
    final ItemStore greedy =
        new ItemStore(
            (held, incoming) -> {
              incoming.setCount(0);
              return 0;
            });
    final ItemStack incoming = new ItemStack(Items.ARROW, 5);
    greedy.room(bag, incoming);
    assertEquals(5, incoming.getCount());
  }

  @Test
  @DisplayName("a slot that takes only part of a stack leaves the rest in the store")
  void partlyTakingSlotLosesNothing() {
    store.put(bag, new ItemStack(Items.ARROW, 7));
    final Slot single =
        new Slot(inventory, 0, 0, 0) {
          @Override
          public int getMaxItemCount() {
            return 1;
          }
        };
    assertTrue(store.clickOnSlot(bag, single, ClickType.RIGHT, player));
    assertEquals(1, inventory.getStack(0).getCount());
    assertEquals(List.of(6), counts());
  }

  @Test
  @DisplayName("a slot that will not give up its item keeps it")
  void lockedSlotKeepsItsItem() {
    inventory.setStack(0, new ItemStack(Items.ARROW, 7));
    final Slot locked =
        new Slot(inventory, 0, 0, 0) {
          @Override
          public boolean canTakeItems(final PlayerEntity taker) {
            return false;
          }
        };
    assertTrue(store.clickOnSlot(bag, locked, ClickType.RIGHT, player));
    assertFalse(
        store.clickWithCursor(
            bag, new ItemStack(Items.STICK), locked, ClickType.RIGHT, player, cursorReference));
    assertEquals(7, inventory.getStack(0).getCount());
    assertTrue(ItemStore.contents(bag).isEmpty());
  }

  @Test
  @DisplayName("a cursor stack that only partly fits keeps the rest on the cursor")
  void partlyFittingCursor() {
    store.put(bag, new ItemStack(Items.STICK, 60));
    cursor = new ItemStack(Items.ARROW, 30);
    assertTrue(store.clickWithCursor(bag, cursor, slot, ClickType.RIGHT, player, cursorReference));
    assertEquals(10, cursor.getCount());
    assertEquals(List.of(20, 60), counts());
  }

  @Test
  @DisplayName("a destroyed store drops what it held")
  void spills() {
    store.put(bag, new ItemStack(Items.ARROW, 7));
    store.put(bag, new ItemStack(Items.STICK, 3));
    final World world = player.getWorld();
    final ItemEntity dropped = mock(ItemEntity.class);
    when(dropped.getStack()).thenReturn(bag);
    when(dropped.getWorld()).thenReturn(world);
    final List<Integer> spilled = new ArrayList<>();
    try (MockedConstruction<ItemEntity> items =
        mockConstruction(
            ItemEntity.class,
            (item, made) -> spilled.add(((ItemStack) made.arguments().get(4)).getCount()))) {
      ItemStore.spill(dropped);
      items.constructed().forEach(item -> verify(world).spawnEntity(item));
    }
    assertEquals(List.of(3, 7), spilled);
    assertTrue(ItemStore.contents(bag).isEmpty());
  }

  private List<Integer> counts() {
    return ItemStore.contents(bag).stream().map(ItemStack::getCount).toList();
  }
}
