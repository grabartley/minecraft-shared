package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class AmmoCountTest {

  private static CarriedSupply carrying(final boolean creative, final ItemStack... stacks) {
    final PlayerInventory inventory = new PlayerInventory(null);
    for (int slot = 0; slot < stacks.length; slot++) {
      inventory.setStack(slot, stacks[slot]);
    }
    return new CarriedSupply(inventory, List.of(), creative);
  }

  private static ItemStack balls(final int count) {
    return new ItemStack(Items.IRON_NUGGET, count);
  }

  private static AmmoCount count(
      final GunSpec spec, final GunState state, final CarriedSupply supply) {
    return AmmoCount.of(spec, spec.stats(), state, supply);
  }

  @Test
  @DisplayName("the count shows the rounds in the gun, what it holds, their type and those carried")
  void counts() {
    final GunState state = GunState.EMPTY.withChamber(balls(1)).withFeed(TestItems.feed(7));
    final AmmoCount count =
        count(
            TestGuns.servicePistol(),
            state,
            carrying(false, balls(30), new ItemStack(Items.GOLD_NUGGET, 9), balls(4)));
    assertEquals(8, count.loaded());
    assertEquals(TestGuns.PISTOL_CAPACITY, count.capacity());
    assertEquals(Items.IRON_NUGGET, count.type().getItem());
    assertEquals(34, count.carried());
    assertFalse(count.endless());
    assertFalse(count.empty());
  }

  @ParameterizedTest(name = "{0} of {1}: low {2}, empty {3}")
  @CsvSource({
    "13, 12, false, false",
    "4, 12, false, false",
    "3, 12, true, false",
    "8, 30, false, false",
    "7, 30, true, false",
    "1, 1, false, false",
    "0, 12, true, true"
  })
  @DisplayName("a gun is low at a quarter of its capacity or less, and empty with none")
  void low(final int loaded, final int capacity, final boolean low, final boolean empty) {
    final AmmoCount count = new AmmoCount(loaded, capacity, ItemStack.EMPTY, 0, false);
    assertEquals(low, count.low());
    assertEquals(empty, count.empty());
  }

  @Test
  @DisplayName("an empty gun shows the round it will load next")
  void emptyShowsNext() {
    final AmmoCount count =
        count(TestGuns.servicePistol(), GunState.EMPTY, carrying(false, balls(5)));
    assertEquals(Items.IRON_NUGGET, count.type().getItem());
    assertEquals(5, count.carried());
  }

  @Test
  @DisplayName("an empty gun with nothing carried still names the round it takes")
  void nothingCarried() {
    final AmmoCount count = count(TestGuns.servicePistol(), GunState.EMPTY, carrying(false));
    assertEquals(Items.IRON_NUGGET, count.type().getItem());
    assertEquals(0, count.carried());
  }

  @Test
  @DisplayName("a muzzle loader part way through its reload is not loaded yet")
  void muzzleMidReload() {
    final GunState seated = GunState.EMPTY.withChamber(balls(1)).withProgress(2);
    assertEquals(0, count(TestGuns.wheellock(), seated, carrying(false)).loaded());
    assertEquals(1, count(TestGuns.wheellock(), seated.withProgress(0), carrying(false)).loaded());
  }

  @Test
  @DisplayName("a creative holder never runs out")
  void endless() {
    assertTrue(count(TestGuns.servicePistol(), GunState.EMPTY, carrying(true)).endless());
  }
}
