package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.ClickType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class MagazineItemTest {

  private static Slot slot(final ItemStack magazine) {
    final SimpleInventory inventory = new SimpleInventory(1);
    inventory.setStack(0, magazine);
    return new Slot(inventory, 0, 0, 0);
  }

  @Test
  @DisplayName("a magazine stacks to one and knows its capacity")
  void capacity() {
    final ItemStack magazine = new ItemStack(TestItems.MAGAZINE);
    assertEquals(1, magazine.getMaxCount());
    assertEquals(TestItems.MAGAZINE_CAPACITY, MagazineItem.capacity(magazine));
    assertEquals(TestItems.MAGAZINE_CAPACITY, TestItems.MAGAZINE.capacity());
    assertEquals(0, MagazineItem.capacity(new ItemStack(Items.BUNDLE)));
  }

  @ParameterizedTest
  @CsvSource({"0, 5, 5, 5", "0, 20, 20, 12", "10, 5, 5, 2", "12, 5, 5, 0", "0, 5, 3, 3"})
  @DisplayName("filling adds as many rounds as fit, up to the most asked for")
  void fills(final int already, final int offered, final int most, final int added) {
    final ItemStack magazine = TestItems.magazine(already);
    assertEquals(
        added, MagazineItem.fill(magazine, new ItemStack(Items.IRON_NUGGET, offered), most));
    assertEquals(already + added, GunComponents.magazine(magazine).count());
  }

  @Test
  @DisplayName("a magazine refuses rounds it does not take and things that are not magazines")
  void refuses() {
    final ItemStack magazine = new ItemStack(TestItems.MAGAZINE);
    assertEquals(0, MagazineItem.fill(magazine, new ItemStack(Items.GOLD_NUGGET, 5), 5));
    assertEquals(
        0, MagazineItem.fill(new ItemStack(Items.BUNDLE), new ItemStack(Items.IRON_NUGGET), 1));
  }

  @Test
  @DisplayName("right clicking rounds onto a magazine loads them from the cursor")
  void clickLoads() {
    final ItemStack magazine = TestItems.magazine(10);
    final ItemStack cursor = new ItemStack(Items.IRON_NUGGET, 5);
    assertTrue(magazine.onClicked(cursor, slot(magazine), ClickType.RIGHT, null, null));
    assertEquals(12, GunComponents.magazine(magazine).count());
    assertEquals(3, cursor.getCount());
  }

  @Test
  @DisplayName("a left click, an empty cursor or the wrong rounds do nothing")
  void clickIgnored() {
    final ItemStack magazine = TestItems.magazine(0);
    final Slot slot = slot(magazine);
    assertFalse(
        magazine.onClicked(new ItemStack(Items.IRON_NUGGET), slot, ClickType.LEFT, null, null));
    assertFalse(magazine.onClicked(ItemStack.EMPTY, slot, ClickType.RIGHT, null, null));
    assertFalse(
        magazine.onClicked(new ItemStack(Items.GOLD_NUGGET), slot, ClickType.RIGHT, null, null));
    assertEquals(0, GunComponents.magazine(magazine).count());
  }

  @ParameterizedTest
  @CsvSource({"0, false, 0", "1, true, 1", "6, true, 7", "12, true, 13"})
  @DisplayName("the bar shows how full the magazine is")
  void bar(final int rounds, final boolean visible, final int step) {
    final ItemStack magazine = TestItems.magazine(rounds);
    assertEquals(visible, magazine.isItemBarVisible());
    assertEquals(step, magazine.getItemBarStep());
    assertEquals(MagazineItem.BAR_COLOUR, magazine.getItemBarColor());
  }

  @Test
  @DisplayName("the tooltip shows rounds out of capacity")
  void tooltip() {
    final List<Text> tooltip = new ArrayList<>();
    TestItems.MAGAZINE.appendTooltip(
        TestItems.magazine(4), Item.TooltipContext.DEFAULT, tooltip, TooltipType.BASIC);
    assertEquals(1, tooltip.size());
    final TranslatableTextContent line = (TranslatableTextContent) tooltip.getFirst().getContent();
    assertEquals("item.grahambartley_guns.rounds", line.getKey());
    assertEquals(List.of(4, TestItems.MAGAZINE_CAPACITY), List.of(line.getArgs()));
  }
}
