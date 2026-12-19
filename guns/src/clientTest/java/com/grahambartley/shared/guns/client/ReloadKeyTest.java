package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloadKeyTest {

  @Test
  @DisplayName("the reload key applies while a gun is in either hand")
  void gunHeld() {
    assertTrue(
        ReloadKey.HOLDING_GUN.holds(holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)));
    assertTrue(
        ReloadKey.HOLDING_GUN.holds(
            holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName("the reload key does not apply to other ranged weapons or an empty hand")
  void noGun() {
    assertFalse(
        ReloadKey.HOLDING_GUN.holds(
            holding(new ItemStack(Items.CROSSBOW), new ItemStack(Items.BOW))));
    assertFalse(ReloadKey.HOLDING_GUN.holds(holding(ItemStack.EMPTY, ItemStack.EMPTY)));
  }

  private static ClientSituation holding(final ItemStack main, final ItemStack off) {
    return new ClientSituation(true, null, List.of(main, off));
  }
}
