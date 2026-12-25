package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunInputTest {

  private static LivingEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("a press that has cleaned nothing can be used")
  void unused() {
    assertFalse(GunInput.spent(false, true, false));
  }

  @Test
  @DisplayName("a press that cleaned a gun is spent until the key is let go")
  void spentUntilLetGo() {
    boolean spent = GunInput.spent(false, true, true);
    spent = GunInput.spent(spent, true, false);
    assertTrue(spent);
    spent = GunInput.spent(spent, false, false);
    assertFalse(spent);
    spent = GunInput.spent(spent, true, false);
    assertFalse(spent);
  }

  @Test
  @DisplayName("letting go part way through a cleaning frees the next press")
  void letGoEarly() {
    assertFalse(GunInput.spent(GunInput.spent(false, true, true), false, true));
  }

  @Test
  @DisplayName("using a gun never plays the item swap movement")
  void gun() {
    assertFalse(GunInput.playsSwap(holder(), new ItemStack(TestItems.PISTOL)));
  }

  @Test
  @DisplayName("any other item plays it as the game does")
  void otherItem() {
    assertTrue(GunInput.playsSwap(holder(), new ItemStack(Items.IRON_NUGGET)));
    assertTrue(GunInput.playsSwap(holder(), ItemStack.EMPTY));
  }

  @Test
  @DisplayName("a tool that cleans a gun does not play it until the cleaning ends")
  void cleaning() {
    final LivingEntity holder = holder();
    final ItemStack tool = new ItemStack(Items.IRON_NUGGET);
    GunHolds.hold(holder, GunHolds.Hold.CLEAN);
    assertFalse(GunInput.playsSwap(holder, tool));
    GunHolds.release(holder);
    assertTrue(GunInput.playsSwap(holder, tool));
  }
}
