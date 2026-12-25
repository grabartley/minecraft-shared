package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.item.GunUse;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunItemTest {

  @AfterEach
  void reset() {
    GunDefinitions.loaded(GunData.EMPTY);
    GunDefinitions.client(GunData.EMPTY);
  }

  private static ItemStack ball() {
    return new ItemStack(Items.IRON_NUGGET);
  }

  @Test
  @DisplayName("a gun is held for as long as the trigger or a reload lasts, with no pose")
  void use() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    assertEquals(GunUse.TICKS, TestItems.PISTOL.getMaxUseTime(gun, null));
    assertEquals(UseAction.NONE, TestItems.PISTOL.getUseAction(gun));
    assertEquals(TestItems.PISTOL_ID, TestItems.PISTOL.gun());
  }

  @Test
  @DisplayName("firing or loading a held gun does not play the game's item swap movement")
  void allowComponentsUpdateAnimation() {
    final ItemStack loaded = new ItemStack(TestItems.PISTOL);
    final ItemStack fired = loaded.copy();
    fired.setDamage(1);
    for (final Hand hand : Hand.values()) {
      assertFalse(TestItems.PISTOL.allowComponentsUpdateAnimation(null, hand, loaded, fired));
    }
  }

  @Test
  @DisplayName("a gun is mended by the item its data names and by nothing else")
  void canRepair() {
    GunDefinitions.loaded(
        new GunData(
            Map.of(
                TestItems.PISTOL_ID,
                TestGuns.mendedWith(TestGuns.wheellock(), TestItems.match(Items.IRON_INGOT))),
            Map.of(),
            Map.of()));
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    assertTrue(TestItems.PISTOL.canRepair(gun, new ItemStack(Items.IRON_INGOT)));
    assertFalse(TestItems.PISTOL.canRepair(gun, new ItemStack(Items.GOLD_INGOT)));
    assertFalse(TestItems.PISTOL.canRepair(gun, ItemStack.EMPTY));
  }

  @Test
  @DisplayName("the server's gun data decides mending over a stale client copy")
  void serverDataDecidesMending() {
    GunDefinitions.loaded(
        new GunData(
            Map.of(
                TestItems.PISTOL_ID,
                TestGuns.mendedWith(TestGuns.wheellock(), TestItems.match(Items.IRON_INGOT))),
            Map.of(),
            Map.of()));
    GunDefinitions.client(
        new GunData(
            Map.of(
                TestItems.PISTOL_ID,
                TestGuns.mendedWith(TestGuns.wheellock(), TestItems.match(Items.GOLD_INGOT))),
            Map.of(),
            Map.of()));
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    assertTrue(TestItems.PISTOL.canRepair(gun, new ItemStack(Items.IRON_INGOT)));
    assertFalse(TestItems.PISTOL.canRepair(gun, new ItemStack(Items.GOLD_INGOT)));
  }

  @Test
  @DisplayName("a client with no server data mends by its synced copy")
  void clientDataMendsWithoutServer() {
    GunDefinitions.client(
        new GunData(
            Map.of(
                TestItems.PISTOL_ID,
                TestGuns.mendedWith(TestGuns.wheellock(), TestItems.match(Items.GOLD_INGOT))),
            Map.of(),
            Map.of()));
    assertTrue(
        TestItems.PISTOL.canRepair(
            new ItemStack(TestItems.PISTOL), new ItemStack(Items.GOLD_INGOT)));
  }

  @Test
  @DisplayName("a gun whose data names no repair item cannot be mended with one")
  void cannotRepairWithoutData() {
    GunDefinitions.loaded(
        new GunData(Map.of(TestItems.PISTOL_ID, TestGuns.wheellock()), Map.of(), Map.of()));
    assertFalse(
        TestItems.PISTOL.canRepair(
            new ItemStack(TestItems.PISTOL), new ItemStack(Items.IRON_INGOT)));
  }

  @Test
  @DisplayName("a gun takes the rounds its data names and reaches its true range")
  void projectilesAndRange() {
    GunDefinitions.loaded(
        new GunData(Map.of(TestItems.PISTOL_ID, TestGuns.wheellock()), Map.of(), Map.of()));
    assertTrue(TestItems.PISTOL.getProjectiles().test(ball()));
    assertFalse(TestItems.PISTOL.getProjectiles().test(new ItemStack(Items.GOLD_NUGGET)));
    assertEquals(
        TestGuns.wheellock().stats().integer(GunStat.TRUE_RANGE), TestItems.PISTOL.getRange());
  }

  @Test
  @DisplayName("a gun with no data takes nothing and has the default range")
  void unknownGun() {
    assertFalse(TestItems.PISTOL.getProjectiles().test(ball()));
    assertEquals((int) GunStat.TRUE_RANGE.defaultValue(), TestItems.PISTOL.getRange());
  }
}
