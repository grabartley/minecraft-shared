package com.grahambartley.shared.controls.client.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.impl.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ClientSituationTest {

  private static final TagKey<Item> BLADES =
      TagKey.of(RegistryKeys.ITEM, Identifier.of("gb_controls", "test_blades"));

  @BeforeAll
  static void bindTag() {
    Registries.ITEM.populateTags(
        Map.of(BLADES, List.of(Registries.ITEM.getEntry(Items.DIAMOND_SWORD))));
  }

  @AfterAll
  static void unbindTag() {
    Registries.ITEM.clearTags();
  }

  @Test
  @DisplayName("with no client running, nothing holds")
  void noClient() {
    final ClientSituation situation = ClientSituation.of(null);
    assertFalse(situation.inWorld());
    assertEquals(Optional.empty(), situation.screen());
    assertFalse(situation.holdingTag(BLADES));
    assertFalse(situation.holdingItem(Item.class));
  }

  @Test
  @DisplayName("in the world with no screen open, the world gets keys")
  void noScreen() {
    final ClientSituation situation = new ClientSituation(true, null, List.of());
    assertTrue(situation.inWorld());
    assertEquals(Optional.empty(), situation.screen());
    assertFalse(new ClientSituation(false, null, List.of()).inWorld());
  }

  @Test
  @DisplayName("behind a pause screen that shows no menu the world still gets keys, as in vanilla")
  void hiddenPauseMenu() {
    final ClientSituation hidden = new ClientSituation(true, new GameMenuScreen(false), List.of());
    assertTrue(hidden.inWorld());
    assertEquals(Optional.empty(), hidden.screen());
    final ClientSituation shown = new ClientSituation(true, new GameMenuScreen(true), List.of());
    assertFalse(shown.inWorld());
    assertEquals(Optional.of(GameMenuScreen.class), shown.screen());
  }

  @Test
  @DisplayName("an item class holds for the item in either hand and every class it extends")
  void holdingItem() {
    final ClientSituation main = holding(new ItemStack(Items.DIAMOND_SWORD), ItemStack.EMPTY);
    assertTrue(main.holdingItem(SwordItem.class));
    assertTrue(main.holdingItem(ToolItem.class));
    assertFalse(main.holdingItem(PickaxeItem.class));
    final ClientSituation off =
        holding(new ItemStack(Items.STICK), new ItemStack(Items.IRON_PICKAXE));
    assertTrue(off.holdingItem(PickaxeItem.class));
    assertFalse(off.holdingItem(SwordItem.class));
  }

  @Test
  @DisplayName("a main hand item class holds only for the item in the main hand")
  void holdingInMainHand() {
    final ClientSituation main = holding(new ItemStack(Items.DIAMOND_SWORD), ItemStack.EMPTY);
    assertTrue(main.holdingInMainHand(SwordItem.class));
    assertTrue(main.holdingInMainHand(ToolItem.class));
    final ClientSituation off =
        holding(new ItemStack(Items.STICK), new ItemStack(Items.DIAMOND_SWORD));
    assertFalse(off.holdingInMainHand(SwordItem.class));
    assertFalse(new ClientSituation(false, null, List.of()).holdingInMainHand(SwordItem.class));
  }

  @Test
  @DisplayName("a tag holds for an item in that tag in either hand")
  void holdingTag() {
    assertTrue(holding(new ItemStack(Items.DIAMOND_SWORD), ItemStack.EMPTY).holdingTag(BLADES));
    assertTrue(
        holding(new ItemStack(Items.STICK), new ItemStack(Items.DIAMOND_SWORD)).holdingTag(BLADES));
    assertFalse(
        holding(new ItemStack(Items.STICK), new ItemStack(Items.IRON_SWORD)).holdingTag(BLADES));
  }

  private static ClientSituation holding(final ItemStack main, final ItemStack off) {
    return new ClientSituation(true, null, List.of(main, off));
  }
}
