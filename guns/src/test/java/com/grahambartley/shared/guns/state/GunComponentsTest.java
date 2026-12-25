package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunComponentsTest {

  @Test
  @DisplayName("the gun state is registered under the module's id")
  void registered() {
    assertEquals(GunComponents.STATE, Registries.DATA_COMPONENT_TYPE.get(Guns.id("gun")));
  }

  @Test
  @DisplayName("a stack with no state reads as an empty gun")
  void emptyByDefault() {
    assertEquals(GunState.EMPTY, GunComponents.state(new ItemStack(Items.CROSSBOW)));
  }

  @Test
  @DisplayName("a state that is set reads back")
  void setsState() {
    final ItemStack gun = new ItemStack(Items.CROSSBOW);
    final GunState state = GunState.EMPTY.withCharge(5).withWear(2);
    GunComponents.set(gun, state);
    assertEquals(state, GunComponents.state(gun));
  }
}
