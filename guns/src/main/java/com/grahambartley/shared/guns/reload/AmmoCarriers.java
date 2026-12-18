package com.grahambartley.shared.guns.reload;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;

public final class AmmoCarriers {

  private AmmoCarriers() {}

  public static List<ItemStack> contents(final ItemStack carrier) {
    final BundleContentsComponent bundle = carrier.get(DataComponentTypes.BUNDLE_CONTENTS);
    if (bundle != null) {
      return bundle.stream().map(ItemStack::copy).toList();
    }
    final ContainerComponent container = carrier.get(DataComponentTypes.CONTAINER);
    return container == null ? List.of() : container.stream().toList();
  }

  public static ItemStack takeOne(final ItemStack carrier, final int index) {
    final List<ItemStack> stacks = new ArrayList<>(contents(carrier));
    if (index < 0 || index >= stacks.size() || stacks.get(index).isEmpty()) {
      return ItemStack.EMPTY;
    }
    final ItemStack taken = stacks.get(index).split(1);
    if (carrier.contains(DataComponentTypes.BUNDLE_CONTENTS)) {
      stacks.removeIf(ItemStack::isEmpty);
      carrier.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(stacks));
    } else {
      carrier.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(stacks));
    }
    return taken;
  }
}
