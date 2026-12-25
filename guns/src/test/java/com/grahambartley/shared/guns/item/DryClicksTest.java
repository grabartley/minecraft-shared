package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class DryClicksTest {

  private final ArmorStandEntity holder = new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  private final ItemStack gun = new ItemStack(TestItems.PISTOL);

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("a dry click is remembered for that gun in that hand only")
  void remembers(final Hand clicked) {
    DryClicks.click(holder, clicked, gun, TestGuns.revolver());
    for (final Hand hand : Hand.values()) {
      assertEquals(hand == clicked, DryClicks.clicked(holder, hand, gun));
    }
    assertFalse(DryClicks.clicked(holder, clicked, new ItemStack(TestItems.PISTOL)));
  }

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("a forgotten click leaves the next press to click again")
  void forgets(final Hand hand) {
    DryClicks.click(holder, hand, gun, TestGuns.revolver());
    DryClicks.forget(holder, hand);
    assertFalse(DryClicks.clicked(holder, hand, gun));
  }
}
