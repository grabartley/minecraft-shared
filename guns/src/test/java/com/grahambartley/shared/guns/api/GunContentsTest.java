package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunContentsTest {

  private static final ItemStack ROUND = new ItemStack(Items.IRON_NUGGET);

  @Test
  @DisplayName("a gun that was never loaded holds nothing")
  void empty() {
    final GunContents contents = GunContents.of(new ItemStack(TestItems.PISTOL));
    assertTrue(contents.chamber().isEmpty());
    assertEquals(0, contents.count());
  }

  @Test
  @DisplayName("what is put in a gun reads back, and its fitted mods stay")
  void putIn() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final Map<String, ItemStack> mods = Map.of("barrel", new ItemStack(TestItems.SUPPRESSOR));
    GunComponents.set(gun, GunState.EMPTY.withMods(mods).withProgress(2));
    new GunContents(ROUND, TestItems.feed(4), 3, 7, 9, true, true).putIn(gun);
    final GunContents read = GunContents.of(gun);
    assertEquals(5, read.count());
    assertTrue(ItemStack.areEqual(ROUND, read.chamber()));
    assertEquals(3, read.charge());
    assertEquals(7, read.wear());
    assertEquals(9, read.sparks());
    assertTrue(read.jammed());
    assertTrue(read.soaked());
    assertEquals(mods.keySet(), FittedMods.list(gun).keySet());
    assertEquals(0, GunComponents.state(gun).progress());
  }

  @Test
  @DisplayName("an item that is not a gun cannot be loaded")
  void onlyGuns() {
    final GunContents contents = GunContents.loaded(ROUND, List.of());
    final ItemStack stick = new ItemStack(Items.STICK);
    assertThrows(IllegalArgumentException.class, () -> contents.putIn(stick));
  }

  @Test
  @DisplayName("a freshly loaded gun is clean, with the rounds given")
  void loaded() {
    final GunContents contents = GunContents.loaded(ROUND, List.of(new ItemStack(Items.FLINT, 2)));
    assertEquals(3, contents.count());
    assertEquals(0, contents.wear());
  }

  @Test
  @DisplayName("changing the stacks that were handed in changes nothing")
  void copies() {
    final ItemStack round = ROUND.copy();
    final GunContents contents = GunContents.loaded(round, List.of());
    round.decrement(1);
    assertEquals(1, contents.count());
  }
}
