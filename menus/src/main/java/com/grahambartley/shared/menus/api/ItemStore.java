package com.grahambartley.shared.menus.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.tooltip.BundleTooltipData;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ClickType;

public final class ItemStore {

  private static final float VOLUME = 0.8f;
  private static final float LOWEST_PITCH = 0.8f;
  private static final float PITCH_SPREAD = 0.4f;

  private final StoreRoom room;

  public ItemStore(final StoreRoom room) {
    this.room = Objects.requireNonNull(room, "room");
  }

  public static List<ItemStack> contents(final ItemStack store) {
    final List<ItemStack> held = new ArrayList<>();
    store
        .getOrDefault(DataComponentTypes.BUNDLE_CONTENTS, BundleContentsComponent.DEFAULT)
        .iterateCopy()
        .forEach(held::add);
    return held;
  }

  public static Optional<TooltipData> tooltip(final ItemStack store) {
    final BundleContentsComponent held = store.get(DataComponentTypes.BUNDLE_CONTENTS);
    return held == null
            || held.isEmpty()
            || store.contains(DataComponentTypes.HIDE_TOOLTIP)
            || store.contains(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP)
        ? Optional.empty()
        : Optional.of(new BundleTooltipData(held));
  }

  public static Optional<ItemStack> take(
      final ItemStack store, final Predicate<ItemStack> wanted, final int most) {
    if (most <= 0 || store.getCount() != 1) {
      return Optional.empty();
    }
    final List<ItemStack> held = contents(store);
    for (final ItemStack stack : held) {
      if (wanted.test(stack)) {
        final ItemStack taken = stack.split(most);
        hold(store, held);
        return Optional.of(taken);
      }
    }
    return Optional.empty();
  }

  public static void spill(final ItemEntity dropped) {
    final ItemStack store = dropped.getStack();
    final List<ItemStack> held = contents(store);
    hold(store, List.of());
    ItemUsage.spawnItemContents(dropped, held);
  }

  public int room(final ItemStack store, final ItemStack incoming) {
    if (store.getCount() != 1 || incoming.isEmpty() || !incoming.getItem().canBeNested()) {
      return 0;
    }
    return Math.clamp(room.roomFor(contents(store), incoming.copy()), 0, incoming.getCount());
  }

  public int put(final ItemStack store, final ItemStack incoming) {
    final int moving = room(store, incoming);
    if (moving > 0) {
      hold(store, merged(contents(store), incoming.split(moving)));
    }
    return moving;
  }

  public boolean clickOnSlot(
      final ItemStack store, final Slot slot, final ClickType click, final PlayerEntity player) {
    if (click != ClickType.RIGHT) {
      return false;
    }
    final ItemStack other = slot.getStack();
    if (other.isEmpty()) {
      takeFirst(store)
          .ifPresent(
              taken -> {
                final int before = taken.getCount();
                final ItemStack left = slot.insertStack(taken);
                if (left.getCount() < before) {
                  sound(player, SoundEvents.ITEM_BUNDLE_REMOVE_ONE);
                }
                add(store, left);
              });
      return true;
    }
    final int wanted = room(store, other);
    if (wanted > 0) {
      final ItemStack moving = slot.takeStackRange(other.getCount(), wanted, player);
      if (!moving.isEmpty()) {
        sound(player, SoundEvents.ITEM_BUNDLE_INSERT);
        add(store, moving);
      }
    }
    return true;
  }

  public boolean clickWithCursor(
      final ItemStack store,
      final ItemStack cursor,
      final Slot slot,
      final ClickType click,
      final PlayerEntity player,
      final StackReference cursorReference) {
    if (click != ClickType.RIGHT || !slot.canTakePartial(player)) {
      return false;
    }
    if (cursor.isEmpty()) {
      takeFirst(store)
          .ifPresent(
              taken -> {
                sound(player, SoundEvents.ITEM_BUNDLE_REMOVE_ONE);
                cursorReference.set(taken);
              });
    } else if (put(store, cursor) > 0) {
      sound(player, SoundEvents.ITEM_BUNDLE_INSERT);
    }
    return true;
  }

  private static Optional<ItemStack> takeFirst(final ItemStack store) {
    return take(store, stack -> true, Integer.MAX_VALUE);
  }

  private static void add(final ItemStack store, final ItemStack incoming) {
    if (!incoming.isEmpty()) {
      hold(store, merged(contents(store), incoming));
    }
  }

  private static List<ItemStack> merged(final List<ItemStack> held, final ItemStack incoming) {
    final List<ItemStack> toppedUp = new ArrayList<>();
    for (final ItemStack stack : held) {
      if (stack.getCount() < stack.getMaxCount()
          && !incoming.isEmpty()
          && ItemStack.areItemsAndComponentsEqual(stack, incoming)) {
        final int moved = Math.min(incoming.getCount(), stack.getMaxCount() - stack.getCount());
        stack.increment(moved);
        incoming.decrement(moved);
        toppedUp.add(stack);
      }
    }
    for (final ItemStack stack : toppedUp) {
      held.removeIf(other -> other == stack);
      held.addFirst(stack);
    }
    while (!incoming.isEmpty()) {
      held.addFirst(incoming.split(incoming.getMaxCount()));
    }
    return held;
  }

  private static void hold(final ItemStack store, final List<ItemStack> held) {
    final List<ItemStack> kept = held.stream().filter(stack -> !stack.isEmpty()).toList();
    if (kept.isEmpty()
        && !store.getDefaultComponents().contains(DataComponentTypes.BUNDLE_CONTENTS)) {
      store.remove(DataComponentTypes.BUNDLE_CONTENTS);
    } else {
      store.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(kept));
    }
  }

  private static void sound(final PlayerEntity player, final SoundEvent sound) {
    player.playSound(
        sound, VOLUME, LOWEST_PITCH + player.getWorld().getRandom().nextFloat() * PITCH_SPREAD);
  }
}
