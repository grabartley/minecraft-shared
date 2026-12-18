package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.TestSupply;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloaderTest {

  private static final ReloadStep CHARGE = ReloadStep.charge(Optional.empty());

  private static ItemStack balls(final int count) {
    return new ItemStack(Items.IRON_NUGGET, count);
  }

  private static Optional<GunState> step(
      final ReloadStep step, final GunSpec spec, final GunState state, final TestSupply supply) {
    return Reloader.step(step, spec, spec.stats(), state, supply);
  }

  @Test
  @DisplayName("charging takes one gunpowder and fills the charge")
  void charges() {
    final GunSpec spec = TestGuns.wheellock();
    final TestSupply supply = new TestSupply(false, new ItemStack(Items.GUNPOWDER, 2));
    final GunState charged = step(CHARGE, spec, GunState.EMPTY, supply).orElseThrow();
    assertEquals(20, charged.charge());
    assertEquals(1, supply.stacks().getFirst().getCount());
    assertTrue(step(CHARGE, spec, GunState.EMPTY, new TestSupply(false)).isEmpty());
  }

  @Test
  @DisplayName("a muzzle loader's steps spend the charge, seat a ball and ram it home")
  void muzzleSteps() {
    final GunSpec spec = TestGuns.wheellock();
    final TestSupply supply = new TestSupply(false, balls(3));
    final GunState primed =
        step(spec.steps().get(0), spec, GunState.EMPTY.withCharge(20), supply).orElseThrow();
    assertEquals(19, primed.charge());
    assertEquals(1, primed.progress());
    final GunState seated = step(spec.steps().get(1), spec, primed, supply).orElseThrow();
    assertTrue(seated.chambered());
    assertEquals(2, seated.progress());
    assertEquals(2, supply.stacks().getFirst().getCount());
    final GunState rammed = step(spec.steps().get(2), spec, seated, supply).orElseThrow();
    assertEquals(0, rammed.progress());
  }

  @Test
  @DisplayName("seating a ball fails when none is carried")
  void seatNeedsBall() {
    final GunSpec spec = TestGuns.wheellock();
    assertTrue(
        step(spec.steps().get(1), spec, GunState.EMPTY.withProgress(1), new TestSupply(false))
            .isEmpty());
  }

  @Test
  @DisplayName("a magazine swap takes the fullest magazine and hands back the old one")
  void swapsMagazine() {
    final GunSpec spec = TestGuns.servicePistol();
    final TestSupply supply =
        new TestSupply(false, TestItems.magazine(5), TestItems.magazine(12), TestItems.magazine(2));
    final GunState state = GunState.EMPTY.withChamber(balls(1)).withMagazine(TestItems.magazine(3));
    final GunState swapped =
        step(spec.steps().get(1), spec, state.withProgress(1), supply).orElseThrow();
    assertEquals(12, Feeds.magazineRounds(swapped.magazine()));
    assertEquals(1, supply.given().size());
    assertEquals(3, Feeds.magazineRounds(supply.given().getFirst()));
    assertEquals(2, supply.stacks().size());
  }

  @Test
  @DisplayName("a magazine swap fails when nothing carried is fuller")
  void swapNeedsFuller() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState state = GunState.EMPTY.withMagazine(TestItems.magazine(6));
    assertTrue(
        step(spec.steps().get(1), spec, state, new TestSupply(false, TestItems.magazine(6)))
            .isEmpty());
  }

  @Test
  @DisplayName("a free supply hands over a full magazine of the gun's first rounds")
  void freeMagazine() {
    final GunSpec spec = TestGuns.servicePistol();
    final TestSupply supply = new TestSupply(true);
    final GunState swapped = step(spec.steps().get(1), spec, GunState.EMPTY, supply).orElseThrow();
    assertEquals(TestItems.MAGAZINE_CAPACITY, Feeds.magazineRounds(swapped.magazine()));
    assertEquals(Items.IRON_NUGGET, GunComponents.magazine(swapped.magazine()).top().getItem());
    assertEquals(
        TestItems.MAGAZINE_CAPACITY,
        Feeds.magazineRounds(Reloader.freeMagazine(spec).orElseThrow()));
    assertTrue(Reloader.freeMagazine(TestGuns.wheellock()).isEmpty());
  }

  @Test
  @DisplayName("a free supply hands over a ball when none is carried")
  void freeRound() {
    final GunSpec spec = TestGuns.wheellock();
    final GunState seated =
        step(spec.steps().get(1), spec, GunState.EMPTY.withProgress(1), new TestSupply(true))
            .orElseThrow();
    assertEquals(Items.IRON_NUGGET, seated.chamber().getItem());
  }

  @Test
  @DisplayName("racking an empty pistol chambers the top round and ends the pass")
  void racks() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState state = GunState.EMPTY.withMagazine(TestItems.magazine(12)).withProgress(2);
    final GunState racked =
        step(spec.steps().get(2), spec, state, new TestSupply(false)).orElseThrow();
    assertTrue(racked.chambered());
    assertEquals(11, Feeds.magazineRounds(racked.magazine()));
    assertEquals(0, racked.progress());
  }

  @Test
  @DisplayName("loading by hand stays on the insert step while there is room and rounds")
  void insertsRounds() {
    final GunSpec spec = TestGuns.shotgun();
    final ReloadStep insert = spec.steps().getFirst();
    final TestSupply supply = new TestSupply(false, balls(2));
    final GunState once = step(insert, spec, GunState.EMPTY, supply).orElseThrow();
    assertEquals(1, Feeds.loaded(spec, once));
    assertEquals(0, once.progress());
    final GunState twice = step(insert, spec, once, supply).orElseThrow();
    assertEquals(2, Feeds.loaded(spec, twice));
    assertEquals(1, twice.progress());
  }

  @Test
  @DisplayName("loading by hand moves on once the tube is full")
  void insertStopsWhenFull() {
    final GunSpec spec = TestGuns.shotgun();
    final GunState nearlyFull = GunState.EMPTY.withFeed(List.of(balls(4)));
    final GunState full =
        step(spec.steps().getFirst(), spec, nearlyFull, new TestSupply(false, balls(9)))
            .orElseThrow();
    assertEquals(5, Feeds.loaded(spec, full));
    assertEquals(1, full.progress());
  }

  @Test
  @DisplayName("a step that needs nothing is always available")
  void availableWithoutSupplies() {
    final GunSpec spec = TestGuns.wheellock();
    final TestSupply none = new TestSupply(false);
    assertTrue(Reloader.available(spec.steps().get(0), spec, GunState.EMPTY, none));
    assertTrue(Reloader.available(spec.steps().get(2), spec, GunState.EMPTY, none));
    assertTrue(
        Reloader.available(TestGuns.servicePistol().steps().get(2), spec, GunState.EMPTY, none));
  }

  @ParameterizedTest
  @EnumSource(
      value = StepAction.class,
      names = {"SEAT_ROUND", "INSERT_ROUND"})
  @DisplayName("a step that takes a round needs one carried, unless the supply is free")
  void availableNeedsRound(final StepAction action) {
    final GunSpec spec = TestGuns.wheellock();
    final ReloadStep step = TestGuns.step("load", action);
    assertFalse(Reloader.available(step, spec, GunState.EMPTY, new TestSupply(false)));
    assertTrue(Reloader.available(step, spec, GunState.EMPTY, new TestSupply(false, balls(1))));
    assertTrue(Reloader.available(step, spec, GunState.EMPTY, new TestSupply(true)));
  }

  @Test
  @DisplayName("charging needs gunpowder carried")
  void availableNeedsCharge() {
    final GunSpec spec = TestGuns.wheellock();
    assertFalse(Reloader.available(CHARGE, spec, GunState.EMPTY, new TestSupply(false)));
    assertTrue(
        Reloader.available(
            CHARGE, spec, GunState.EMPTY, new TestSupply(false, new ItemStack(Items.GUNPOWDER))));
  }

  @Test
  @DisplayName("a swap needs a carried magazine fuller than the one in the gun")
  void availableNeedsFullerMagazine() {
    final GunSpec spec = TestGuns.servicePistol();
    final ReloadStep swap = spec.steps().get(1);
    final GunState state = GunState.EMPTY.withMagazine(TestItems.magazine(6));
    assertFalse(
        Reloader.available(swap, spec, state, new TestSupply(false, TestItems.magazine(6))));
    assertTrue(Reloader.available(swap, spec, state, new TestSupply(false, TestItems.magazine(7))));
  }
}
