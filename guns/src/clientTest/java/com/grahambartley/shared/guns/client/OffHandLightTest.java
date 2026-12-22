package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.List;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class OffHandLightTest {

  @ParameterizedTest(name = "gun in the off hand {0}, light {1}: {2}")
  @CsvSource({"true, true, true", "true, false, false", "false, true, false"})
  @DisplayName("holds with a gun that has a light in the off hand")
  void holds(final boolean gun, final boolean light, final boolean applies) {
    final ItemStack off = gun ? new ItemStack(TestItems.PISTOL) : ItemStack.EMPTY;
    assertEquals(
        applies,
        new OffHandLight(() -> light)
            .holds(new ClientSituation(true, null, List.of(ItemStack.EMPTY, off))));
  }

  @Test
  @DisplayName("implies a gun in either hand but not in the main hand")
  void implies() {
    final OffHandLight condition = new OffHandLight(() -> true);
    assertTrue(condition.implies(condition));
    assertTrue(condition.implies(GunKeys.HOLDING_GUN));
    assertFalse(condition.implies(GunKeys.GUN_IN_MAIN_HAND));
  }
}
