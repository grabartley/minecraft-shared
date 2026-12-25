package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.data.GunTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

public final class CarriedSupply implements GunSupply {

  private record Found(ItemStack carrier, int index, ItemStack stack) {}

  private final PlayerInventory inventory;
  private final List<ItemStack> worn;
  private final boolean creative;

  public CarriedSupply(final PlayerEntity player) {
    this(
        player.getInventory(),
        GunEvents.WORN_SUPPLIES.invoker().worn(player),
        player.isInCreativeMode());
  }

  CarriedSupply(
      final PlayerInventory inventory, final List<ItemStack> worn, final boolean creative) {
    this.inventory = inventory;
    this.worn = worn;
    this.creative = creative;
  }

  @Override
  public boolean has(final Predicate<ItemStack> wanted) {
    return found(wanted).findAny().isPresent();
  }

  @Override
  public Optional<ItemStack> take(final Predicate<ItemStack> wanted) {
    return found(wanted).findFirst().map(this::taken);
  }

  public int count(final Predicate<ItemStack> wanted) {
    return found(wanted).mapToInt(found -> found.stack().getCount()).sum();
  }

  public Optional<ItemStack> first(final Predicate<ItemStack> wanted) {
    return found(wanted).findFirst().map(found -> found.stack().copyWithCount(1));
  }

  @Override
  public void give(final ItemStack stack) {
    if (!stack.isEmpty() && !creative) {
      inventory.offerOrDrop(stack);
    }
  }

  @Override
  public boolean free() {
    return creative;
  }

  private ItemStack taken(final Found found) {
    if (creative) {
      return found.stack().copyWithCount(1);
    }
    if (found.carrier().isEmpty()) {
      return inventory.getStack(found.index()).split(1);
    }
    return takeOne(found.carrier(), found.index());
  }

  private Stream<Found> found(final Predicate<ItemStack> wanted) {
    final List<Found> found = new ArrayList<>();
    for (final ItemStack carrier : carriers()) {
      final List<ItemStack> contents = contents(carrier);
      for (int index = 0; index < contents.size(); index++) {
        if (wanted.test(contents.get(index))) {
          found.add(new Found(carrier, index, contents.get(index)));
        }
      }
    }
    for (int slot = 0; slot < inventory.size(); slot++) {
      final ItemStack stack = inventory.getStack(slot);
      if (wanted.test(stack)) {
        found.add(new Found(ItemStack.EMPTY, slot, stack));
      }
    }
    return found.stream();
  }

  private List<ItemStack> carriers() {
    final List<ItemStack> carriers = new ArrayList<>(worn);
    for (int slot = 0; slot < inventory.size(); slot++) {
      final ItemStack stack = inventory.getStack(slot);
      if (stack.isIn(GunTags.AMMO_CARRIERS) && carriers.stream().noneMatch(seen -> seen == stack)) {
        carriers.add(stack);
      }
    }
    return carriers;
  }

  static List<ItemStack> contents(final ItemStack carrier) {
    final BundleContentsComponent bundle = carrier.get(DataComponentTypes.BUNDLE_CONTENTS);
    if (bundle != null) {
      return bundle.stream().map(ItemStack::copy).toList();
    }
    final ContainerComponent container = carrier.get(DataComponentTypes.CONTAINER);
    return container == null ? List.of() : container.stream().toList();
  }

  static ItemStack takeOne(final ItemStack carrier, final int index) {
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
