package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class CarriedSupplyTest {

  private static boolean ball(final ItemStack stack) {
    return stack.isOf(Items.IRON_NUGGET);
  }

  private static ItemStack pouch(final int balls) {
    final ItemStack pouch = new ItemStack(Items.BUNDLE);
    pouch.set(
        DataComponentTypes.BUNDLE_CONTENTS,
        new BundleContentsComponent(List.of(new ItemStack(Items.IRON_NUGGET, balls))));
    return pouch;
  }

  private static PlayerInventory inventory(final ItemStack... stacks) {
    final PlayerInventory inventory = new PlayerInventory(null);
    for (int slot = 0; slot < stacks.length; slot++) {
      inventory.setStack(slot, stacks[slot]);
    }
    return inventory;
  }

  private static int balls(final PlayerInventory inventory, final ItemStack pouch) {
    int count = 0;
    for (int slot = 0; slot < inventory.size(); slot++) {
      count += ball(inventory.getStack(slot)) ? inventory.getStack(slot).getCount() : 0;
    }
    for (final ItemStack held : CarriedSupply.contents(pouch)) {
      count += held.getCount();
    }
    return count;
  }

  @Test
  @DisplayName("rounds come out of a worn carrier before loose ones")
  void carriersFirst() {
    final ItemStack pouch = pouch(3);
    final PlayerInventory inventory = inventory(new ItemStack(Items.IRON_NUGGET, 5));
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(pouch), false);
    supply.take(CarriedSupplyTest::ball).orElseThrow();
    assertEquals(2, CarriedSupply.contents(pouch).getFirst().getCount());
    assertEquals(5, inventory.getStack(0).getCount());
  }

  @Test
  @DisplayName("taking a round moves exactly one, so none are made or lost")
  void conservesRounds() {
    final ItemStack pouch = pouch(1);
    final PlayerInventory inventory = inventory(new ItemStack(Items.IRON_NUGGET, 2));
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(pouch), false);
    final int before = balls(inventory, pouch);
    int taken = 0;
    while (supply.has(CarriedSupplyTest::ball)) {
      taken += supply.take(CarriedSupplyTest::ball).orElseThrow().getCount();
    }
    assertEquals(before, taken);
    assertEquals(0, balls(inventory, pouch));
  }

  @Test
  @DisplayName("a creative holder takes copies and nothing leaves the inventory")
  void creativeTakesCopies() {
    final PlayerInventory inventory = inventory(new ItemStack(Items.IRON_NUGGET, 4));
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(), true);
    assertTrue(supply.free());
    assertEquals(1, supply.take(CarriedSupplyTest::ball).orElseThrow().getCount());
    assertEquals(4, inventory.getStack(0).getCount());
    supply.give(new ItemStack(Items.IRON_NUGGET));
    assertEquals(4, inventory.getStack(0).getCount());
  }

  @Test
  @DisplayName("what a reload gives back goes into the inventory")
  void givesBack() {
    final PlayerInventory inventory = inventory();
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(), false);
    assertFalse(supply.free());
    assertFalse(supply.has(CarriedSupplyTest::ball));
    supply.give(new ItemStack(Items.IRON_NUGGET, 2));
    assertEquals(2, balls(inventory, ItemStack.EMPTY));
  }

  @Test
  @DisplayName("counting adds up worn carriers and loose stacks and leaves them where they are")
  void counts() {
    final ItemStack pouch = pouch(3);
    final PlayerInventory inventory =
        inventory(
            new ItemStack(Items.IRON_NUGGET, 5),
            new ItemStack(Items.GOLD_NUGGET, 7),
            new ItemStack(Items.IRON_NUGGET, 2));
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(pouch), false);
    assertEquals(10, supply.count(CarriedSupplyTest::ball));
    assertEquals(10, balls(inventory, pouch));
  }

  @Test
  @DisplayName("the first match is what a reload would take, copied and left in place")
  void first() {
    final PlayerInventory inventory =
        inventory(new ItemStack(Items.GOLD_NUGGET, 7), new ItemStack(Items.IRON_NUGGET, 2));
    final CarriedSupply supply = new CarriedSupply(inventory, List.of(), false);
    final ItemStack first = supply.first(CarriedSupplyTest::ball).orElseThrow();
    assertTrue(ItemStack.areEqual(new ItemStack(Items.IRON_NUGGET), first));
    assertEquals(2, balls(inventory, ItemStack.EMPTY));
    assertTrue(supply.first(stack -> stack.isOf(Items.CLOCK)).isEmpty());
  }

  private static ItemStack bundle(final ItemStack... held) {
    final ItemStack bundle = new ItemStack(Items.BUNDLE);
    bundle.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(List.of(held)));
    return bundle;
  }

  private static ItemStack box(final ItemStack... held) {
    final ItemStack box = new ItemStack(Items.SHULKER_BOX);
    box.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(held)));
    return box;
  }

  @Test
  @DisplayName("a carrier with nothing inside holds nothing")
  void emptyCarrier() {
    assertTrue(CarriedSupply.contents(new ItemStack(Items.STICK)).isEmpty());
  }

  @Test
  @DisplayName("a bundle shows copies of what it holds")
  void bundleContents() {
    final ItemStack bundle = bundle(new ItemStack(Items.IRON_NUGGET, 3));
    final List<ItemStack> contents = CarriedSupply.contents(bundle);
    assertEquals(1, contents.size());
    contents.getFirst().setCount(1);
    assertEquals(3, CarriedSupply.contents(bundle).getFirst().getCount());
  }

  @Test
  @DisplayName("taking from a bundle takes one and drops stacks that run out")
  void takesFromBundle() {
    final ItemStack bundle =
        bundle(new ItemStack(Items.GUNPOWDER, 1), new ItemStack(Items.IRON_NUGGET, 2));
    final ItemStack taken = CarriedSupply.takeOne(bundle, 0);
    assertEquals(Items.GUNPOWDER, taken.getItem());
    assertEquals(1, taken.getCount());
    final List<ItemStack> left = CarriedSupply.contents(bundle);
    assertEquals(1, left.size());
    assertEquals(2, left.getFirst().getCount());
  }

  @Test
  @DisplayName("taking from a container takes one and keeps its slots")
  void takesFromContainer() {
    final ItemStack box = box(new ItemStack(Items.IRON_NUGGET, 2), new ItemStack(Items.GUNPOWDER));
    assertEquals(Items.GUNPOWDER, CarriedSupply.takeOne(box, 1).getItem());
    assertEquals(2, CarriedSupply.contents(box).getFirst().getCount());
    assertTrue(
        CarriedSupply.contents(box).stream().noneMatch(stack -> stack.isOf(Items.GUNPOWDER)));
  }

  @Test
  @DisplayName("taking from a slot that is out of range gives nothing")
  void outOfRange() {
    final ItemStack bundle = bundle(new ItemStack(Items.IRON_NUGGET));
    assertTrue(CarriedSupply.takeOne(bundle, -1).isEmpty());
    assertTrue(CarriedSupply.takeOne(bundle, 1).isEmpty());
    assertEquals(1, CarriedSupply.contents(bundle).getFirst().getCount());
  }
}
