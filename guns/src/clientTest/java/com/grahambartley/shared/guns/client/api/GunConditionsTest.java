package com.grahambartley.shared.guns.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunConditionsTest {

  @Test
  @DisplayName("nothing to reload is narrower than holding a gun, and is one condition")
  void implies() {
    assertTrue(GunConditions.nothingToReload().implies(Conditions.holdingItem(GunItem.class)));
    assertFalse(Conditions.holdingItem(GunItem.class).implies(GunConditions.nothingToReload()));
    assertEquals(GunConditions.nothingToReload(), GunConditions.nothingToReload());
  }

  @Test
  @DisplayName("nothing to reload does not hold with no gun in hand")
  void noGun() {
    assertFalse(
        GunConditions.nothingToReload()
            .holds(new ClientSituation(true, null, List.of(ItemStack.EMPTY, ItemStack.EMPTY))));
  }
}
