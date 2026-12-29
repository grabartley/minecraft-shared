package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.TestSupply;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloaderTest {

  private static final ReloadStep CHARGE = ReloadStep.charge(Optional.empty());

  private static ItemStack balls(final int count) {
    return new ItemStack(Items.IRON_NUGGET, count);
  }

  private static boolean available(
      final ReloadStep step, final GunSpec spec, final GunState state, final TestSupply supply) {
    return Reloader.available(step, spec, spec.stats(), state, supply);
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
    final GunState state = GunState.EMPTY.withFeed(TestItems.feed(12)).withProgress(2);
    final GunState racked =
        step(spec.steps().get(2), spec, state, new TestSupply(false)).orElseThrow();
    assertTrue(racked.chambered());
    assertEquals(11, Stacks.count(racked.feed()));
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
    assertTrue(available(spec.steps().get(0), spec, GunState.EMPTY, none));
    assertTrue(available(spec.steps().get(2), spec, GunState.EMPTY, none));
    assertTrue(available(TestGuns.servicePistol().steps().get(2), spec, GunState.EMPTY, none));
  }

  @ParameterizedTest
  @EnumSource(
      value = StepAction.class,
      names = {"SEAT_ROUND", "INSERT_ROUND"})
  @DisplayName("a step that takes a round needs one carried, unless the supply is free")
  void availableNeedsRound(final StepAction action) {
    final GunSpec spec = TestGuns.wheellock();
    final ReloadStep step = TestGuns.step("load", action);
    assertFalse(available(step, spec, GunState.EMPTY, new TestSupply(false)));
    assertTrue(available(step, spec, GunState.EMPTY, new TestSupply(false, balls(1))));
    assertTrue(available(step, spec, GunState.EMPTY, new TestSupply(true)));
  }

  @Test
  @DisplayName("charging needs gunpowder carried")
  void availableNeedsCharge() {
    final GunSpec spec = TestGuns.wheellock();
    assertFalse(available(CHARGE, spec, GunState.EMPTY, new TestSupply(false)));
    assertTrue(
        available(
            CHARGE, spec, GunState.EMPTY, new TestSupply(false, new ItemStack(Items.GUNPOWDER))));
  }

  @Test
  @DisplayName("a revolver speedloads only with a speedloader carried and a speedloader time set")
  void speedloads() {
    final GunSpec spec = TestGuns.revolver();
    final TestSupply loader = new TestSupply(false, new ItemStack(Items.CLOCK));
    assertTrue(Reloader.speedloads(spec, spec.stats(), loader));
    assertTrue(Reloader.speedloads(spec, spec.stats(), new TestSupply(true)));
    assertFalse(Reloader.speedloads(spec, spec.stats(), new TestSupply(false, balls(6))));
    assertFalse(
        Reloader.speedloads(spec, spec.stats().with(GunStat.SPEEDLOADER_RELOAD_TICKS, 0), loader));
    assertFalse(Reloader.speedloads(TestGuns.shotgun(), spec.stats(), loader));
  }

  @Test
  @DisplayName("a speedloader fills every empty chamber of the cylinder in one step and is kept")
  void speedloaderFillsCylinder() {
    final GunSpec spec = TestGuns.revolver();
    final TestSupply supply = new TestSupply(false, new ItemStack(Items.CLOCK), balls(9));
    final GunState loaded =
        step(spec.steps().getFirst(), spec, GunState.EMPTY.withFeed(List.of(balls(1))), supply)
            .orElseThrow();
    assertTrue(loaded.chambered());
    assertEquals(6, Feeds.loaded(spec, loaded));
    assertTrue(Feeds.full(spec, spec.stats(), loaded));
    assertEquals(0, loaded.progress());
    assertEquals(List.of(1, 4), supply.stacks().stream().map(ItemStack::getCount).toList());
  }

  @Test
  @DisplayName("without a speedloader a revolver loads one round a step, the chamber first")
  void revolverLoadsByHand() {
    final GunSpec spec = TestGuns.revolver();
    final TestSupply supply = new TestSupply(false, balls(9));
    final GunState first =
        step(spec.steps().getFirst(), spec, GunState.EMPTY, supply).orElseThrow();
    assertTrue(first.chambered());
    assertTrue(first.feed().isEmpty());
    final GunState second = step(spec.steps().getFirst(), spec, first, supply).orElseThrow();
    assertEquals(2, Feeds.loaded(spec, second));
    assertEquals(1, second.feed().size());
  }

  @Test
  @DisplayName("a gun with a rack step fills its tube and leaves the chamber to the rack")
  void tubeLeavesChamberToRack() {
    final GunSpec spec = TestGuns.shotgun();
    final GunState loaded =
        step(spec.steps().getFirst(), spec, GunState.EMPTY, new TestSupply(false, balls(9)))
            .orElseThrow();
    assertFalse(loaded.chambered());
    assertEquals(1, Feeds.loaded(spec, loaded));
  }

  @Test
  @DisplayName("an insert step with a full tube passes on to the rack, even with no rounds carried")
  void fullTubeGoesToRack() {
    final GunSpec spec = TestGuns.shotgun();
    final GunState full = GunState.EMPTY.withFeed(List.of(balls(5)));
    final TestSupply none = new TestSupply(false);
    assertTrue(available(spec.steps().getFirst(), spec, full, none));
    final GunState inserted = step(spec.steps().getFirst(), spec, full, none).orElseThrow();
    assertEquals(5, Feeds.loaded(spec, inserted));
    assertEquals(1, inserted.progress());
    final GunState racked = step(spec.steps().get(1), spec, inserted, none).orElseThrow();
    assertTrue(racked.chambered());
    assertEquals(0, racked.progress());
  }

  @ParameterizedTest(name = "{0} in the gun, {1} carried: {2} in, {3} left over")
  @CsvSource({"0, 30, 12, 18", "3, 30, 12, 21", "3, 4, 7, 0", "0, 1, 1, 0"})
  @DisplayName("the insert step fills the gun from loose rounds and spends exactly what it takes")
  void insertFills(final int before, final int carried, final int after, final int left) {
    final GunSpec spec = TestGuns.servicePistol();
    final TestSupply supply = new TestSupply(false, balls(carried));
    final GunState state =
        GunState.EMPTY.withChamber(balls(1)).withFeed(TestItems.feed(before)).withProgress(1);
    final GunState filled = step(spec.steps().get(1), spec, state, supply).orElseThrow();
    assertEquals(after, Stacks.count(filled.feed()));
    assertEquals(left, supply.stacks().stream().mapToInt(ItemStack::getCount).sum());
    assertEquals(0, filled.progress());
  }

  @Test
  @DisplayName("the insert step fails when no round that fits is carried")
  void insertNeedsRounds() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState state = GunState.EMPTY.withChamber(balls(1)).withFeed(TestItems.feed(6));
    final TestSupply wrong = new TestSupply(false, new ItemStack(Items.GOLD_NUGGET, 9));
    assertTrue(step(spec.steps().get(1), spec, state, wrong).isEmpty());
    assertFalse(available(spec.steps().get(1), spec, state, wrong));
    assertTrue(available(spec.steps().get(1), spec, state, new TestSupply(false, balls(1))));
  }

  @Test
  @DisplayName("a magazine mod's larger capacity is filled in the same step")
  void insertFillsLargerCapacity() {
    final GunSpec spec = TestGuns.servicePistol();
    final TestSupply supply = new TestSupply(false, balls(22));
    final GunState filled =
        Reloader.step(
                spec.steps().get(1),
                spec,
                spec.stats().with(GunStat.CAPACITY, 18),
                GunState.EMPTY,
                supply)
            .orElseThrow();
    assertEquals(18, Stacks.count(filled.feed()));
    assertEquals(4, supply.stacks().getFirst().getCount());
  }

  @Test
  @DisplayName("a free supply fills the gun with its first round when none is carried")
  void freeSupplyFills() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState filled =
        step(spec.steps().get(1), spec, GunState.EMPTY, new TestSupply(true)).orElseThrow();
    assertEquals(TestGuns.PISTOL_CAPACITY, Stacks.count(filled.feed()));
    assertEquals(Items.IRON_NUGGET, Stacks.top(filled.feed()).getItem());
  }

  @Test
  @DisplayName("a reload is worth starting only when it would load or chamber something")
  void worthwhile() {
    final GunSpec spec = TestGuns.servicePistol();
    final TestSupply none = new TestSupply(false);
    final TestSupply some = new TestSupply(false, balls(1));
    final GunState partial = GunState.EMPTY.withChamber(balls(1)).withFeed(TestItems.feed(3));
    final GunState full = partial.withFeed(TestItems.feed(TestGuns.PISTOL_CAPACITY));
    assertFalse(Reloader.worthwhile(spec, spec.stats(), partial, none));
    assertTrue(Reloader.worthwhile(spec, spec.stats(), partial, some));
    assertTrue(Reloader.worthwhile(spec, spec.stats(), partial, new TestSupply(true)));
    assertFalse(Reloader.worthwhile(spec, spec.stats(), full, some));
    assertTrue(
        Reloader.worthwhile(spec, spec.stats(), GunState.EMPTY.withFeed(TestItems.feed(3)), none));
  }

  @ParameterizedTest(name = "steps done {0}, ball seated {1}, balls carried {2}, free {3}: {4}")
  @CsvSource({
    "0, false, 0, false, false",
    "1, false, 0, false, false",
    "0, false, 1, false, true",
    "1, false, 1, false, true",
    "0, false, 0, true, true",
    "2, true, 0, false, true"
  })
  @DisplayName("a muzzle loader is worth reloading with a ball to seat or one already seated")
  void worthwhileMuzzle(
      final int progress,
      final boolean seated,
      final int carried,
      final boolean free,
      final boolean worthwhile) {
    final GunSpec spec = TestGuns.wheellock();
    final GunState state =
        GunState.EMPTY
            .withCharge(5)
            .withChamber(seated ? balls(1) : ItemStack.EMPTY)
            .withProgress(progress);
    final TestSupply supply =
        carried == 0 ? new TestSupply(free) : new TestSupply(free, balls(carried));
    assertEquals(worthwhile, Reloader.worthwhile(spec, spec.stats(), state, supply));
  }
}
