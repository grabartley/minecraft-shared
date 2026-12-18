package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.MagazineContents;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

public class MagazineItem extends Item {

  static final int BAR_COLOUR = 0xC8A24B;
  static final int BAR_STEPS = 13;

  private final int capacity;
  private final ItemMatch rounds;

  public MagazineItem(final Settings settings, final int capacity, final ItemMatch rounds) {
    super(settings.maxCount(1));
    this.capacity = capacity;
    this.rounds = rounds;
  }

  public static int capacity(final ItemStack magazine) {
    return magazine.getItem() instanceof MagazineItem item ? item.capacity : 0;
  }

  public int capacity() {
    return capacity;
  }

  public ItemMatch rounds() {
    return rounds;
  }

  public static int fill(final ItemStack magazine, final ItemStack round, final int most) {
    if (!(magazine.getItem() instanceof MagazineItem item) || !item.rounds.matches(round)) {
      return 0;
    }
    final MagazineContents contents = GunComponents.magazine(magazine);
    final int added = Math.min(Math.min(most, round.getCount()), item.capacity - contents.count());
    if (added <= 0) {
      return 0;
    }
    GunComponents.setMagazine(magazine, contents.pushed(round.copyWithCount(added)));
    return added;
  }

  @Override
  public boolean onClicked(
      final ItemStack magazine,
      final ItemStack cursor,
      final Slot slot,
      final ClickType click,
      final PlayerEntity player,
      final StackReference cursorReference) {
    if (click != ClickType.RIGHT || cursor.isEmpty() || !slot.canTakePartial(player)) {
      return false;
    }
    final int added = fill(magazine, cursor, cursor.getCount());
    if (added <= 0) {
      return false;
    }
    cursor.decrementUnlessCreative(added, player);
    return true;
  }

  @Override
  public boolean isItemBarVisible(final ItemStack magazine) {
    return !GunComponents.magazine(magazine).isEmpty();
  }

  @Override
  public int getItemBarStep(final ItemStack magazine) {
    return MathHelper.clamp(
        Math.round(BAR_STEPS * GunComponents.magazine(magazine).count() / (float) capacity),
        0,
        BAR_STEPS);
  }

  @Override
  public int getItemBarColor(final ItemStack magazine) {
    return BAR_COLOUR;
  }

  @Override
  public void appendTooltip(
      final ItemStack magazine,
      final TooltipContext context,
      final List<Text> tooltip,
      final TooltipType type) {
    tooltip.add(
        Text.translatable(
                "item.grahambartley_guns.rounds",
                GunComponents.magazine(magazine).count(),
                capacity)
            .formatted(Formatting.GRAY));
  }
}
