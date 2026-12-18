package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.Optional;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class KeyedReloadsTest {

  private static ArmorStandEntity holding(final ItemStack main, final ItemStack off) {
    final ArmorStandEntity holder = new ArmorStandEntity(EntityType.ARMOR_STAND, null);
    holder.setStackInHand(Hand.MAIN_HAND, main);
    holder.setStackInHand(Hand.OFF_HAND, off);
    return holder;
  }

  @Test
  @DisplayName("the reload key reloads the gun in the main hand first")
  void mainHandFirst() {
    assertEquals(
        Optional.of(Hand.MAIN_HAND),
        KeyedReloads.gunHand(
            holding(new ItemStack(TestItems.PISTOL), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName("the reload key finds a gun held in the other hand")
  void offHand() {
    assertEquals(
        Optional.of(Hand.OFF_HAND),
        KeyedReloads.gunHand(holding(new ItemStack(Items.TORCH), new ItemStack(TestItems.PISTOL))));
  }

  @Test
  @DisplayName("a holder with no gun has nothing to reload")
  void noGun() {
    final ArmorStandEntity holder = holding(new ItemStack(Items.TORCH), ItemStack.EMPTY);
    assertEquals(Optional.empty(), KeyedReloads.gunHand(holder));
    assertFalse(KeyedReloads.start(holder));
    assertFalse(KeyedReloads.reloading(holder));
  }

  @Test
  @DisplayName("stopping or attacking when no reload is running changes nothing")
  void stopWithoutReload() {
    final ArmorStandEntity holder = holding(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY);
    KeyedReloads.attacking(holder, Hand.OFF_HAND);
    KeyedReloads.stop(holder);
    assertFalse(KeyedReloads.reloading(holder));
  }
}
