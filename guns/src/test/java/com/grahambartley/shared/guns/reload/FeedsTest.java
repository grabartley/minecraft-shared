package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.StatChange;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class FeedsTest {

  private static ItemStack ball() {
    return new ItemStack(Items.IRON_NUGGET);
  }

  private static GunState fed(final boolean chambered, final int rounds) {
    final GunState state = GunState.EMPTY.withFeed(TestItems.feed(rounds));
    return chambered ? state.withChamber(ball()) : state;
  }

  @Test
  @DisplayName("a muzzle loader holds one round")
  void muzzle() {
    final GunSpec spec = TestGuns.wheellock();
    final GunState loaded = GunState.EMPTY.withCharge(19).withChamber(ball());
    assertEquals(1, Feeds.loaded(spec, loaded));
    assertEquals(0, Feeds.loaded(spec, GunState.EMPTY));
    assertEquals(1, Feeds.capacity(spec, spec.stats()));
    assertTrue(Feeds.full(spec, spec.stats(), loaded));
    assertFalse(Feeds.full(spec, spec.stats(), loaded.withProgress(1)));
    assertFalse(Feeds.full(spec, spec.stats(), GunState.EMPTY));
    assertSame(GunState.EMPTY, Feeds.chamberNext(spec, GunState.EMPTY));
  }

  @ParameterizedTest
  @CsvSource({"false, 0, 0", "true, 0, 1", "false, 5, 5", "true, 12, 13"})
  @DisplayName(
      "a magazine gun counts its chamber and its magazine, and the chambered round is extra")
  void magazineLoaded(final boolean chambered, final int rounds, final int loaded) {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState state = fed(chambered, rounds);
    assertEquals(loaded, Feeds.loaded(spec, state));
    assertEquals(TestGuns.PISTOL_CAPACITY, Feeds.capacity(spec, spec.stats()));
  }

  @Test
  @DisplayName("a magazine gun is full only with a full magazine and a round chambered")
  void magazineFull() {
    final GunSpec spec = TestGuns.servicePistol();
    assertTrue(Feeds.full(spec, spec.stats(), fed(true, TestGuns.PISTOL_CAPACITY)));
    assertFalse(Feeds.full(spec, spec.stats(), fed(false, TestGuns.PISTOL_CAPACITY)));
    assertFalse(Feeds.full(spec, spec.stats(), fed(true, TestGuns.PISTOL_CAPACITY - 1)));
    assertFalse(Feeds.full(spec, spec.stats(), GunState.EMPTY.withChamber(ball())));
    assertFalse(
        Feeds.full(spec, spec.stats(), fed(true, TestGuns.PISTOL_CAPACITY).withProgress(1)));
  }

  @Test
  @DisplayName("chambering from a magazine takes its top round")
  void chambersFromMagazine() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState chambered = Feeds.chamberNext(spec, fed(false, 3));
    assertTrue(chambered.chambered());
    assertEquals(2, Stacks.count(chambered.feed()));
    assertSame(chambered, Feeds.chamberNext(spec, chambered));
    final GunState dry = fed(false, 0);
    assertSame(dry, Feeds.chamberNext(spec, dry));
  }

  @ParameterizedTest
  @CsvSource({"false, 0, 0, false", "true, 0, 1, false", "true, 4, 5, false", "true, 5, 6, true"})
  @DisplayName("a gun loaded by hand counts its tube and chamber against its capacity")
  void handFedLoaded(
      final boolean chambered, final int rounds, final int loaded, final boolean full) {
    final GunSpec spec = TestGuns.shotgun();
    final GunState state = fed(chambered, rounds);
    assertEquals(loaded, Feeds.loaded(spec, state));
    assertEquals(5, Feeds.capacity(spec, spec.stats()));
    assertEquals(full, Feeds.full(spec, spec.stats(), state));
  }

  @Test
  @DisplayName("chambering by hand takes a round from the tube")
  void chambersByHand() {
    final GunSpec spec = TestGuns.shotgun();
    final GunState chambered = Feeds.chamberNext(spec, fed(false, 2));
    assertTrue(chambered.chambered());
    assertEquals(2, Feeds.loaded(spec, chambered));
    final GunState dry = fed(false, 0);
    assertSame(dry, Feeds.chamberNext(spec, dry));
  }

  @ParameterizedTest(name = "capacity times {0}: {1} rounds")
  @CsvSource({"1, 12", "1.5, 18", "2, 24"})
  @DisplayName("a magazine mod that multiplies the capacity changes what the gun holds")
  void magazineMods(final double times, final int capacity) {
    final GunSpec spec = TestGuns.servicePistol();
    final GunStats stats =
        StatChanges.apply(
            spec.stats(), List.of(StatChanges.of(GunStat.CAPACITY, StatChange.multiply(times))));
    assertEquals(capacity, Feeds.capacity(spec, stats));
    assertTrue(Feeds.full(spec, stats, fed(true, capacity)));
    assertFalse(Feeds.full(spec, stats, fed(true, capacity - 1)));
  }

  @Test
  @DisplayName("a gun with no rack step counts its chamber as part of its capacity")
  void revolverCapacity() {
    final GunSpec spec = TestGuns.revolver();
    assertEquals(6, Feeds.capacity(spec, spec.stats()));
  }

  @Test
  @DisplayName("a pushed round goes in the feed, or straight in the chamber with no rack step")
  void pushed() {
    final GunState racked = Feeds.pushed(TestGuns.servicePistol(), GunState.EMPTY, ball());
    assertFalse(racked.chambered());
    assertEquals(1, Stacks.count(racked.feed()));
    final GunState direct = Feeds.pushed(TestGuns.revolver(), GunState.EMPTY, ball());
    assertTrue(direct.chambered());
    assertEquals(List.of(), direct.feed());
  }
}
