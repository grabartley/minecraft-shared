package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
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

  private static GunState magazineFed(final boolean chambered, final int rounds) {
    final GunState state = GunState.EMPTY.withMagazine(TestItems.magazine(rounds));
    return chambered ? state.withChamber(ball()) : state;
  }

  private static GunState handFed(final boolean chambered, final int rounds) {
    final GunState state =
        GunState.EMPTY.withFeed(
            rounds == 0 ? List.of() : List.of(new ItemStack(Items.IRON_NUGGET, rounds)));
    return chambered ? state.withChamber(ball()) : state;
  }

  @Test
  @DisplayName("a muzzle loader holds one round")
  void muzzle() {
    final GunSpec spec = TestGuns.wheellock();
    final GunState loaded = GunState.EMPTY.withCharge(19).withChamber(ball());
    assertEquals(1, Feeds.loaded(spec, loaded));
    assertEquals(0, Feeds.loaded(spec, GunState.EMPTY));
    assertEquals(1, Feeds.capacity(spec, spec.stats(), loaded));
    assertTrue(Feeds.full(spec, spec.stats(), loaded));
    assertFalse(Feeds.full(spec, spec.stats(), loaded.withProgress(1)));
    assertFalse(Feeds.full(spec, spec.stats(), GunState.EMPTY));
    assertSame(GunState.EMPTY, Feeds.chamberNext(spec, GunState.EMPTY));
  }

  @ParameterizedTest
  @CsvSource({"false, 0, 0", "true, 0, 1", "false, 5, 5", "true, 12, 13"})
  @DisplayName("a magazine gun counts its chamber and its magazine")
  void magazineLoaded(final boolean chambered, final int rounds, final int loaded) {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState state = magazineFed(chambered, rounds);
    assertEquals(loaded, Feeds.loaded(spec, state));
    assertEquals(TestItems.MAGAZINE_CAPACITY + 1, Feeds.capacity(spec, spec.stats(), state));
  }

  @Test
  @DisplayName("a magazine gun is full only with a full magazine and a round chambered")
  void magazineFull() {
    final GunSpec spec = TestGuns.servicePistol();
    assertTrue(Feeds.full(spec, spec.stats(), magazineFed(true, TestItems.MAGAZINE_CAPACITY)));
    assertFalse(Feeds.full(spec, spec.stats(), magazineFed(false, TestItems.MAGAZINE_CAPACITY)));
    assertFalse(Feeds.full(spec, spec.stats(), magazineFed(true, TestItems.MAGAZINE_CAPACITY - 1)));
    assertFalse(Feeds.full(spec, spec.stats(), GunState.EMPTY.withChamber(ball())));
    assertFalse(
        Feeds.full(
            spec, spec.stats(), magazineFed(true, TestItems.MAGAZINE_CAPACITY).withProgress(1)));
  }

  @Test
  @DisplayName("chambering from a magazine takes its top round")
  void chambersFromMagazine() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState chambered = Feeds.chamberNext(spec, magazineFed(false, 3));
    assertTrue(chambered.chambered());
    assertEquals(2, Feeds.magazineRounds(chambered.magazine()));
    assertSame(chambered, Feeds.chamberNext(spec, chambered));
    final GunState dry = magazineFed(false, 0);
    assertSame(dry, Feeds.chamberNext(spec, dry));
  }

  @Test
  @DisplayName("chambering a magazine gun leaves the magazine it came from untouched")
  void chamberingCopiesMagazine() {
    final GunState before = magazineFed(false, 3);
    Feeds.chamberNext(TestGuns.servicePistol(), before);
    assertEquals(3, GunComponents.magazine(before.magazine()).count());
  }

  @ParameterizedTest
  @CsvSource({"false, 0, 0, false", "true, 0, 1, false", "true, 4, 5, false", "true, 5, 6, true"})
  @DisplayName("a gun loaded by hand counts its tube and chamber against its capacity")
  void handFedLoaded(
      final boolean chambered, final int rounds, final int loaded, final boolean full) {
    final GunSpec spec = TestGuns.shotgun();
    final GunState state = handFed(chambered, rounds);
    assertEquals(loaded, Feeds.loaded(spec, state));
    assertEquals(6, Feeds.capacity(spec, spec.stats(), state));
    assertEquals(full, Feeds.full(spec, spec.stats(), state));
  }

  @Test
  @DisplayName("chambering by hand takes a round from the tube")
  void chambersByHand() {
    final GunSpec spec = TestGuns.shotgun();
    final GunState chambered = Feeds.chamberNext(spec, handFed(false, 2));
    assertTrue(chambered.chambered());
    assertEquals(2, Feeds.loaded(spec, chambered));
    final GunState dry = handFed(false, 0);
    assertSame(dry, Feeds.chamberNext(spec, dry));
  }

  @Test
  @DisplayName("a magazine's rounds are counted from its contents")
  void magazineRounds() {
    assertEquals(7, Feeds.magazineRounds(TestItems.magazine(7)));
    assertEquals(0, Feeds.magazineRounds(ItemStack.EMPTY));
  }

  @ParameterizedTest(name = "scale {0}: {1} rounds")
  @CsvSource({"1, 12", "1.5, 18", "2, 24", "0.5, 6"})
  @DisplayName("a magazine holds its own capacity times the gun's magazine scale")
  void magazineCapacity(final double scale, final int capacity) {
    final GunStats stats = GunStats.DEFAULTS.with(GunStat.MAGAZINE_SCALE, scale);
    assertEquals(capacity, Feeds.magazineCapacity(stats, TestItems.magazine(0)));
    assertEquals(
        capacity + 1,
        Feeds.capacity(
            TestGuns.servicePistol(), stats, GunState.EMPTY.withMagazine(TestItems.magazine(0))));
  }

  @ParameterizedTest(name = "scale {0}: {1}")
  @CsvSource({"1, false", "0.5, false", "1.5, true"})
  @DisplayName("only a scale above one lets a magazine take more than it was made for")
  void scalesMagazines(final double scale, final boolean scales) {
    assertEquals(
        scales, Feeds.scalesMagazines(GunStats.DEFAULTS.with(GunStat.MAGAZINE_SCALE, scale)));
  }
}
