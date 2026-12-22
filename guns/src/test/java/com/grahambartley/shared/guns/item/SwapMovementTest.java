package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SwapMovementTest {

  private static LivingEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("using a gun never plays the item swap movement")
  void gun() {
    assertFalse(SwapMovement.plays(holder(), new ItemStack(TestItems.PISTOL)));
  }

  @Test
  @DisplayName("any other item plays it as the game does")
  void otherItem() {
    assertTrue(SwapMovement.plays(holder(), new ItemStack(Items.IRON_NUGGET)));
    assertTrue(SwapMovement.plays(holder(), ItemStack.EMPTY));
  }

  @Test
  @DisplayName("a tool that cleans a gun does not play it until the cleaning ends")
  void cleaning() {
    final LivingEntity holder = holder();
    final ItemStack tool = new ItemStack(Items.IRON_NUGGET);
    GunHolds.hold(holder, GunHolds.Hold.CLEAN);
    assertFalse(SwapMovement.plays(holder, tool));
    GunHolds.release(holder);
    assertTrue(SwapMovement.plays(holder, tool));
  }
}
