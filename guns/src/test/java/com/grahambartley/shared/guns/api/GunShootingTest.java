package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.fire.BulletEntity;
import com.grahambartley.shared.guns.fire.Flight;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunShootingTest {

  @AfterEach
  void reset() {
    GunDefinitions.loaded(GunData.EMPTY);
  }

  private static ItemStack gun(final GunSpec spec, final GunState state) {
    GunDefinitions.loaded(new GunData(Map.of(TestItems.PISTOL_ID, spec), Map.of(), Map.of()));
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunComponents.set(gun, state);
    return gun;
  }

  @ParameterizedTest(name = "loaded {0}, jammed {1}, reload steps done {2}: ready {3}")
  @CsvSource({
    "true, false, 0, true",
    "false, false, 0, false",
    "true, true, 0, false",
    "true, false, 2, false"
  })
  @DisplayName("a gun in neither hand is ready once it is loaded, working and rammed")
  void readyOutOfHand(
      final boolean loaded, final boolean jammed, final int steps, final boolean ready) {
    final GunState state =
        GunState.EMPTY
            .withChamber(loaded ? new ItemStack(Items.IRON_NUGGET) : ItemStack.EMPTY)
            .withJammed(jammed)
            .withProgress(steps);
    final ItemStack gun = gun(TestGuns.wheellock(), state);
    final LivingEntity holder = TestGuns.holder(ItemStack.EMPTY, ItemStack.EMPTY);
    assertFalse(GunShooting.ready(holder, Hand.OFF_HAND));
    assertEquals(ready, GunShooting.ready(holder, Hand.OFF_HAND, gun));
  }

  @ParameterizedTest(name = "loaded {0}, jammed {1}, reload steps done {2}: loaded {3}")
  @CsvSource({
    "true, false, 0, true",
    "false, false, 0, false",
    "true, true, 0, false",
    "true, false, 2, false"
  })
  @DisplayName("a gun is loaded once it holds a round that is rammed and it works")
  void loaded(final boolean round, final boolean jammed, final int steps, final boolean loaded) {
    final GunState state =
        GunState.EMPTY
            .withChamber(round ? new ItemStack(Items.IRON_NUGGET) : ItemStack.EMPTY)
            .withJammed(jammed)
            .withProgress(steps);
    final LivingEntity holder = TestGuns.holder(gun(TestGuns.wheellock(), state), ItemStack.EMPTY);
    assertEquals(loaded, GunShooting.loaded(holder, Hand.MAIN_HAND));
    assertFalse(GunShooting.loaded(holder, Hand.OFF_HAND));
  }

  @Test
  @DisplayName("a loaded gun in a sprinting player's hand is loaded but not ready")
  void loadedWhileSprinting() {
    final World world = mock(World.class);
    final PlayerInventory inventory = mock(PlayerInventory.class);
    final PlayerEntity player = mock(PlayerEntity.class);
    final ItemStack gun =
        gun(TestGuns.wheellock(), GunState.EMPTY.withChamber(new ItemStack(Items.IRON_NUGGET)));
    when(player.getWorld()).thenReturn(world);
    when(player.getInventory()).thenReturn(inventory);
    when(player.getMainHandStack()).thenReturn(gun);
    when(player.getOffHandStack()).thenReturn(ItemStack.EMPTY);
    when(player.getStackInHand(Hand.MAIN_HAND)).thenReturn(gun);
    when(player.getStackInHand(Hand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
    when(player.isSprinting()).thenReturn(true);
    assertTrue(GunShooting.loaded(player, Hand.MAIN_HAND));
    assertFalse(GunShooting.ready(player, Hand.MAIN_HAND));
  }

  @ParameterizedTest(name = "pierces_shields {0}, Piercing {1}: goes through a shield {2}")
  @CsvSource({"0, 0, false", "1, 0, true", "0, 1, true", "1, 4, true"})
  @DisplayName("a shot goes through shields when its stats or the Piercing enchantment say so")
  void piercesShields(final double stat, final byte piercing, final boolean pierces) {
    final BulletEntity bullet = mock(BulletEntity.class);
    when(bullet.flight())
        .thenReturn(
            Flight.of(new GunStats(Map.of(GunStat.PIERCES_SHIELDS, stat)), GunEffects.NONE));
    when(bullet.getPierceLevel()).thenReturn(piercing);
    assertEquals(pierces, GunShooting.piercesShields(damageFrom(bullet)));
  }

  @ParameterizedTest
  @ValueSource(classes = {LivingEntity.class, ArrowEntity.class})
  @DisplayName("damage from anything but a gun does not go through shields")
  void otherDamageMeetsShields(final Class<? extends Entity> kind) {
    assertFalse(GunShooting.piercesShields(damageFrom(mock(kind))));
  }

  @Test
  @DisplayName("damage from nothing in particular does not go through shields")
  void sourcelessDamageMeetsShields() {
    assertFalse(GunShooting.piercesShields(damageFrom(null)));
  }

  private static DamageSource damageFrom(final Entity projectile) {
    final DamageSource source = mock(DamageSource.class);
    when(source.getSource()).thenReturn(projectile);
    return source;
  }

  @ParameterizedTest(name = "a {0} handed gun, the other hand full {1}: ready {2}")
  @CsvSource({"ONE, false, true", "ONE, true, true", "TWO, false, true", "TWO, true, false"})
  @DisplayName("a two handed gun in neither hand is not ready while the other hand is full")
  void readyBesideAFullHand(final Hands hands, final boolean full, final boolean ready) {
    final ItemStack gun =
        gun(
            TestGuns.crowdable(hands),
            GunState.EMPTY.withChamber(new ItemStack(Items.IRON_NUGGET)));
    final LivingEntity holder =
        TestGuns.holder(full ? new ItemStack(Items.TORCH) : ItemStack.EMPTY, ItemStack.EMPTY);
    assertEquals(ready, GunShooting.ready(holder, Hand.OFF_HAND, gun));
  }
}
