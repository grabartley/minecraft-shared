package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.data.GunTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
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

  @Override
  public Optional<ItemStack> takeFullest(
      final Predicate<ItemStack> wanted, final ToIntFunction<ItemStack> fullness) {
    Found best = null;
    for (final Found found : found(wanted).toList()) {
      if (best == null || fullness.applyAsInt(found.stack()) > fullness.applyAsInt(best.stack())) {
        best = found;
      }
    }
    return Optional.ofNullable(best).map(this::taken);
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
    return AmmoCarriers.takeOne(found.carrier(), found.index());
  }

  private Stream<Found> found(final Predicate<ItemStack> wanted) {
    final List<Found> found = new ArrayList<>();
    for (final ItemStack carrier : carriers()) {
      final List<ItemStack> contents = AmmoCarriers.contents(carrier);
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
}
