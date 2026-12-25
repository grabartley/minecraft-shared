package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class PressedClearsTest {

  private static ArmorStandEntity holding(final Hand hand) {
    final ArmorStandEntity holder = new ArmorStandEntity(EntityType.ARMOR_STAND, null);
    holder.setStackInHand(hand, new ItemStack(TestItems.PISTOL));
    return holder;
  }

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("a press clears the gun in that hand and no other")
  void clearsOneHand(final Hand pressed) {
    final ArmorStandEntity holder = holding(pressed);
    PressedClears.press(holder, pressed, holder.getStackInHand(pressed), TestGuns.revolver());
    assertTrue(PressedClears.clearing(holder));
    for (final Hand hand : Hand.values()) {
      assertEquals(
          hand == pressed, PressedClears.clearing(holder, hand, holder.getStackInHand(hand)));
    }
  }

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("a clear belongs to the gun that was pressed, not to one put in its place")
  void anotherGun(final Hand hand) {
    final ArmorStandEntity holder = holding(hand);
    PressedClears.press(holder, hand, holder.getStackInHand(hand), TestGuns.revolver());
    holder.setStackInHand(hand, new ItemStack(TestItems.PISTOL));
    assertFalse(PressedClears.clearing(holder));
  }

  @Test
  @DisplayName("nobody clears a jam before a press")
  void idle() {
    assertFalse(PressedClears.clearing(holding(Hand.MAIN_HAND)));
  }
}
