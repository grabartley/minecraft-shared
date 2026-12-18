package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class AmmoCarriersTest {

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
  void empty() {
    assertTrue(AmmoCarriers.contents(new ItemStack(Items.STICK)).isEmpty());
  }

  @Test
  @DisplayName("a bundle shows copies of what it holds")
  void bundleContents() {
    final ItemStack bundle = bundle(new ItemStack(Items.IRON_NUGGET, 3));
    final List<ItemStack> contents = AmmoCarriers.contents(bundle);
    assertEquals(1, contents.size());
    contents.getFirst().setCount(1);
    assertEquals(3, AmmoCarriers.contents(bundle).getFirst().getCount());
  }

  @Test
  @DisplayName("taking from a bundle takes one and drops stacks that run out")
  void takesFromBundle() {
    final ItemStack bundle =
        bundle(new ItemStack(Items.GUNPOWDER, 1), new ItemStack(Items.IRON_NUGGET, 2));
    final ItemStack taken = AmmoCarriers.takeOne(bundle, 0);
    assertEquals(Items.GUNPOWDER, taken.getItem());
    assertEquals(1, taken.getCount());
    final List<ItemStack> left = AmmoCarriers.contents(bundle);
    assertEquals(1, left.size());
    assertEquals(2, left.getFirst().getCount());
  }

  @Test
  @DisplayName("taking from a container takes one and keeps its slots")
  void takesFromContainer() {
    final ItemStack box = box(new ItemStack(Items.IRON_NUGGET, 2), new ItemStack(Items.GUNPOWDER));
    assertEquals(Items.GUNPOWDER, AmmoCarriers.takeOne(box, 1).getItem());
    assertEquals(2, AmmoCarriers.contents(box).getFirst().getCount());
    assertTrue(AmmoCarriers.contents(box).stream().noneMatch(stack -> stack.isOf(Items.GUNPOWDER)));
  }

  @Test
  @DisplayName("taking from a slot that is out of range gives nothing")
  void outOfRange() {
    final ItemStack bundle = bundle(new ItemStack(Items.IRON_NUGGET));
    assertTrue(AmmoCarriers.takeOne(bundle, -1).isEmpty());
    assertTrue(AmmoCarriers.takeOne(bundle, 1).isEmpty());
    assertEquals(1, AmmoCarriers.contents(bundle).getFirst().getCount());
  }
}
