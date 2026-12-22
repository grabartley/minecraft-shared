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
class InteractConditionTest {

  @ParameterizedTest(name = "main hand {0}, off hand {1}, light {2}: {3}")
  @CsvSource({
    "true, false, false, true",
    "false, true, true, true",
    "false, true, false, false",
    "false, false, true, false"
  })
  @DisplayName(
      "the interact key applies with a gun in the main hand or a gun light in the off hand")
  void holds(final boolean main, final boolean off, final boolean light, final boolean applies) {
    assertEquals(applies, new InteractCondition(() -> light).holds(holding(gun(main), gun(off))));
  }

  @Test
  @DisplayName("the interact key beats a binding that only needs a gun in either hand")
  void implies() {
    final InteractCondition condition = new InteractCondition(() -> true);
    assertTrue(condition.implies(GunKeys.HOLDING_GUN));
    assertFalse(condition.implies(GunKeys.GUN_IN_MAIN_HAND));
  }

  private static ItemStack gun(final boolean held) {
    return held ? new ItemStack(TestItems.PISTOL) : ItemStack.EMPTY;
  }

  private static ClientSituation holding(final ItemStack main, final ItemStack off) {
    return new ClientSituation(true, null, List.of(main, off));
  }
}
