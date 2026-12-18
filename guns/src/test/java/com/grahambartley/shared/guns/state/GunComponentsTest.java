package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunComponentsTest {

  private static ComponentType<LegacyGunState> legacy;

  private static ComponentType<LegacyGunState> legacy() {
    if (legacy == null) {
      legacy = GunMigration.adoptComponent(Identifier.of("old_mod", "components_test_gun"));
    }
    return legacy;
  }

  @Test
  @DisplayName("the components are registered under the module's ids")
  void registered() {
    assertEquals(GunComponents.STATE, Registries.DATA_COMPONENT_TYPE.get(Guns.id("gun")));
    assertEquals(GunComponents.MAGAZINE, Registries.DATA_COMPONENT_TYPE.get(Guns.id("magazine")));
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

  @Test
  @DisplayName("an old component reads as the moved state before it is migrated")
  void readsLegacy() {
    final ItemStack gun = new ItemStack(Items.CROSSBOW);
    final LegacyGunState old = new LegacyGunState(12, new ItemStack(Items.IRON_NUGGET), 3, 4, 2);
    gun.set(legacy(), old);
    assertEquals(old.moved(), GunComponents.state(gun));
  }

  @Test
  @DisplayName("migrating moves the old component into the new one and removes it")
  void migrates() {
    final ItemStack gun = new ItemStack(Items.CROSSBOW);
    final LegacyGunState old = new LegacyGunState(12, new ItemStack(Items.IRON_NUGGET), 3, 4, 2);
    gun.set(legacy(), old);
    assertTrue(GunComponents.migrate(gun));
    assertFalse(gun.contains(legacy()));
    assertEquals(old.moved(), gun.get(GunComponents.STATE));
    assertFalse(GunComponents.migrate(gun));
  }

  @Test
  @DisplayName("setting a state drops any old component so it cannot win later")
  void setDropsLegacy() {
    final ItemStack gun = new ItemStack(Items.CROSSBOW);
    gun.set(legacy(), new LegacyGunState(12, ItemStack.EMPTY, 0, 0, 0));
    GunComponents.set(gun, GunState.EMPTY.withCharge(1));
    assertFalse(gun.contains(legacy()));
    assertEquals(1, GunComponents.state(gun).charge());
  }

  @Test
  @DisplayName("a magazine's contents read back and default to empty")
  void magazine() {
    final ItemStack magazine = new ItemStack(Items.BUNDLE);
    assertEquals(MagazineContents.EMPTY, GunComponents.magazine(magazine));
    final MagazineContents contents =
        new MagazineContents(List.of(new ItemStack(Items.IRON_NUGGET, 3)));
    GunComponents.setMagazine(magazine, contents);
    assertEquals(contents, GunComponents.magazine(magazine));
  }
}
