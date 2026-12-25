package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.WaterRule;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class CarriedTest {

  private static ItemStack ball() {
    return new ItemStack(Items.IRON_NUGGET);
  }

  private static GunSpec soaking(final GunSpec base, final WaterRule water) {
    return TestGuns.reshaped(base, base.action(), water, base.modSlots());
  }

  @Test
  @DisplayName("water washes the round out of a gun that loses its round")
  void losesRound() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunComponents.set(gun, GunState.EMPTY.withCharge(5).withChamber(ball()).withProgress(2));
    Carried.soak(gun, soaking(TestGuns.wheellock(), WaterRule.LOSE_ROUND));
    final GunState washed = GunComponents.state(gun);
    assertFalse(washed.chambered());
    assertEquals(0, washed.progress());
    assertEquals(5, washed.charge());
  }

  @Test
  @DisplayName("water marks a gun that jams as soaked and keeps its load")
  void soaksForJam() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final GunState loaded = GunState.EMPTY.withChamber(ball());
    GunComponents.set(gun, loaded);
    Carried.soak(gun, soaking(TestGuns.servicePistol(), WaterRule.JAM));
    assertEquals(loaded.withSoaked(true), GunComponents.state(gun));
  }

  @ParameterizedTest
  @EnumSource(WaterRule.class)
  @DisplayName("water does nothing to an empty gun that loses its round or one that ignores it")
  void waterIgnored(final WaterRule water) {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final GunState state =
        water == WaterRule.NONE
            ? GunState.EMPTY.withChamber(ball())
            : GunState.EMPTY.withSoaked(water == WaterRule.JAM);
    GunComponents.set(gun, state);
    Carried.soak(gun, soaking(TestGuns.servicePistol(), water));
    assertEquals(state, GunComponents.state(gun));
  }
}
