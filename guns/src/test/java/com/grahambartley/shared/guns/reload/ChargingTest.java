package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ChargingTest {

  private static final ItemStack POWDER = new ItemStack(Items.GUNPOWDER);

  @Test
  @DisplayName("an empty muzzle loader takes its powder by hand")
  void takesPowderWhenEmpty() {
    assertTrue(Charging.takes(Optional.of(TestGuns.wheellock()), GunState.EMPTY, POWDER));
  }

  @Test
  @DisplayName("a gun with charge left takes no more until it runs out")
  void refusesWhileCharged() {
    assertFalse(
        Charging.takes(Optional.of(TestGuns.wheellock()), GunState.EMPTY.withCharge(1), POWDER));
  }

  @Test
  @DisplayName("only the gun's own powder fills it")
  void refusesOtherItems() {
    assertFalse(
        Charging.takes(
            Optional.of(TestGuns.wheellock()), GunState.EMPTY, new ItemStack(Items.SUGAR)));
  }

  @Test
  @DisplayName("a gun that needs no powder, or has no data, never takes it")
  void refusesWithoutCharge() {
    assertFalse(Charging.takes(Optional.of(TestGuns.servicePistol()), GunState.EMPTY, POWDER));
    assertFalse(Charging.takes(Optional.empty(), GunState.EMPTY, POWDER));
  }
}
