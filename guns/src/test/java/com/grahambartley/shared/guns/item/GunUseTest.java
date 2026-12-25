package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunUseTest {

  private static ItemStack ball() {
    return new ItemStack(Items.IRON_NUGGET);
  }

  @Test
  @DisplayName("clearing a cycling gun throws the jammed round away and chambers the next")
  void clearsCycling() {
    final GunState jammed =
        GunState.EMPTY.withChamber(ball()).withFeed(TestItems.feed(4)).withJammed(true);
    final GunState cleared = GunUse.cleared(TestGuns.servicePistol(), jammed);
    assertFalse(cleared.jammed());
    assertTrue(cleared.chambered());
    assertEquals(3, Stacks.count(cleared.feed()));
  }

  @Test
  @DisplayName("clearing a muzzle loader keeps its load")
  void clearsMuzzleLoader() {
    final GunState jammed = GunState.EMPTY.withCharge(5).withChamber(ball()).withJammed(true);
    assertEquals(jammed.withJammed(false), GunUse.cleared(TestGuns.wheellock(), jammed));
  }
}
