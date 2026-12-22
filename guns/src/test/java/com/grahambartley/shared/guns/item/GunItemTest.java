package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.WaterRule;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.UseAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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

  private static GunSpec soaking(final GunSpec base, final WaterRule water) {
    return TestGuns.reshaped(base, base.action(), water, base.modSlots());
  }

  @Test
  @DisplayName("a gun is held for as long as the trigger or a reload lasts, with no pose")
  void use() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    assertEquals(GunItem.USE_TICKS, TestItems.PISTOL.getMaxUseTime(gun, null));
    assertEquals(UseAction.NONE, TestItems.PISTOL.getUseAction(gun));
    assertEquals(TestItems.PISTOL_ID, TestItems.PISTOL.gun());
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

  @Test
  @DisplayName("clearing a cycling gun throws the jammed round away and chambers the next")
  void clearsCycling() {
    final GunState jammed =
        GunState.EMPTY.withChamber(ball()).withFeed(TestItems.feed(4)).withJammed(true);
    final GunState cleared = GunItem.cleared(TestGuns.servicePistol(), jammed);
    assertFalse(cleared.jammed());
    assertTrue(cleared.chambered());
    assertEquals(3, Stacks.count(cleared.feed()));
  }

  @Test
  @DisplayName("clearing a muzzle loader keeps its load")
  void clearsMuzzleLoader() {
    final GunState jammed = GunState.EMPTY.withCharge(5).withChamber(ball()).withJammed(true);
    assertEquals(jammed.withJammed(false), GunItem.cleared(TestGuns.wheellock(), jammed));
  }

  @Test
  @DisplayName("water washes the round out of a gun that loses its round")
  void losesRound() {
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    GunComponents.set(gun, GunState.EMPTY.withCharge(5).withChamber(ball()).withProgress(2));
    GunItem.soak(gun, soaking(TestGuns.wheellock(), WaterRule.LOSE_ROUND));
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
    GunItem.soak(gun, soaking(TestGuns.servicePistol(), WaterRule.JAM));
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
    GunItem.soak(gun, soaking(TestGuns.servicePistol(), water));
    assertEquals(state, GunComponents.state(gun));
  }
}
