package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.controls.impl.Candidate;
import com.grahambartley.shared.controls.impl.KeyChoice;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunKeysTest {

  @Test
  @DisplayName("the gun keys apply while a gun is in either hand")
  void gunHeld() {
    assertTrue(
        GunKeys.HOLDING_GUN.holds(holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)));
    assertTrue(
        GunKeys.HOLDING_GUN.holds(
            holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName("the gun keys do not apply to other ranged weapons or an empty hand")
  void noGun() {
    assertFalse(
        GunKeys.HOLDING_GUN.holds(
            holding(new ItemStack(Items.CROSSBOW), new ItemStack(Items.BOW))));
    assertFalse(GunKeys.HOLDING_GUN.holds(holding(ItemStack.EMPTY, ItemStack.EMPTY)));
  }

  @Test
  @DisplayName("the interact key applies only while the gun is in the main hand")
  void interactNeedsMainHand() {
    assertTrue(
        GunKeys.GUN_IN_MAIN_HAND.holds(holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)));
    assertFalse(
        GunKeys.GUN_IN_MAIN_HAND.holds(
            holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName(
      "on a shared key, a gun key beats a binding that only needs the world while a gun is held")
  void reloadBeatsAWorldBinding() {
    final List<Candidate<String>> onKey =
        List.of(
            new Candidate<>("power", Set.of(Conditions.inWorld())),
            new Candidate<>("reload", GunKeys.CONDITIONS));
    assertEquals(
        Optional.of("reload"),
        KeyChoice.choose(onKey, holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY), null));
    assertEquals(
        Optional.of("power"),
        KeyChoice.choose(onKey, holding(ItemStack.EMPTY, ItemStack.EMPTY), null));
  }

  private static ClientSituation holding(final ItemStack main, final ItemStack off) {
    return new ClientSituation(true, null, List.of(main, off));
  }
}
