package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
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
class CleaningTest {

  private static ItemStack pistol(final int wear) {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunComponents.set(gun, GunState.EMPTY.withWear(wear));
    return gun;
  }

  private static ArmorStandEntity holding(final ItemStack off) {
    final ArmorStandEntity holder = new ArmorStandEntity(EntityType.ARMOR_STAND, null);
    holder.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.STICK));
    holder.setStackInHand(Hand.OFF_HAND, off);
    return holder;
  }

  @Test
  @DisplayName("a cleaning tool cleans the worn gun in the other hand")
  void wornGunInOtherHand() {
    assertEquals(Optional.of(Hand.OFF_HAND), Cleaning.gunHand(holding(pistol(3)), Hand.MAIN_HAND));
  }

  @Test
  @DisplayName("a clean gun needs no cleaning")
  void cleanGun() {
    assertEquals(Optional.empty(), Cleaning.gunHand(holding(pistol(0)), Hand.MAIN_HAND));
  }

  @Test
  @DisplayName("there is nothing to clean without a gun in the other hand")
  void noGun() {
    assertEquals(
        Optional.empty(), Cleaning.gunHand(holding(new ItemStack(Items.TORCH)), Hand.MAIN_HAND));
  }
}
