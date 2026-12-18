package com.grahambartley.shared.guns;

import com.grahambartley.shared.guns.api.GunSupply;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.item.ItemStack;

public final class TestSupply implements GunSupply {

  private final List<ItemStack> stacks;
  private final boolean free;
  private final List<ItemStack> given = new ArrayList<>();

  public TestSupply(final boolean free, final ItemStack... stacks) {
    this.free = free;
    this.stacks = new ArrayList<>(List.of(stacks));
  }

  public List<ItemStack> stacks() {
    return stacks.stream().filter(stack -> !stack.isEmpty()).toList();
  }

  public List<ItemStack> given() {
    return given;
  }

  @Override
  public boolean has(final Predicate<ItemStack> wanted) {
    return stacks().stream().anyMatch(wanted);
  }

  @Override
  public Optional<ItemStack> take(final Predicate<ItemStack> wanted) {
    return stacks().stream().filter(wanted).findFirst().map(stack -> stack.split(1));
  }

  @Override
  public Optional<ItemStack> takeFullest(
      final Predicate<ItemStack> wanted, final ToIntFunction<ItemStack> fullness) {
    return stacks().stream()
        .filter(wanted)
        .max(Comparator.comparingInt(fullness))
        .map(stack -> stack.split(1));
  }

  @Override
  public void give(final ItemStack stack) {
    given.add(stack);
  }

  @Override
  public boolean free() {
    return free;
  }
}
