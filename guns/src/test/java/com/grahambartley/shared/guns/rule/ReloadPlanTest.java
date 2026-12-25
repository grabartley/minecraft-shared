package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ReloadPlanTest {

  private static GunState state(
      final int charge, final int progress, final boolean chambered, final boolean jammed) {
    return GunState.EMPTY
        .withCharge(charge)
        .withProgress(progress)
        .withChamber(chambered ? new ItemStack(Items.IRON_NUGGET) : ItemStack.EMPTY)
        .withJammed(jammed);
  }

  private static List<String> names(final List<ReloadStep> steps) {
    return steps.stream().map(ReloadStep::name).toList();
  }

  private static List<String> expected(final String names) {
    return names.isEmpty() ? List.of() : Arrays.asList(names.split(" "));
  }

  @ParameterizedTest(name = "muzzle {0}, progress {1}, chambered {2}, jammed {3}: {4}")
  @CsvSource({
    "true, 0, true, false, true",
    "true, 2, true, false, false",
    "true, 0, false, false, false",
    "true, 0, true, true, false",
    "false, 0, true, false, true",
    "false, 1, true, false, true",
    "false, 0, false, false, false",
    "false, 1, true, true, false"
  })
  @DisplayName(
      "a gun fires with a round chambered and no jam, and a muzzle loader only once reloaded")
  void fireable(
      final boolean muzzle,
      final int progress,
      final boolean chambered,
      final boolean jammed,
      final boolean fireable) {
    final GunSpec spec = muzzle ? TestGuns.wheellock() : TestGuns.servicePistol();
    assertEquals(fireable, ReloadPlan.fireable(spec, state(0, progress, chambered, jammed)));
  }

  @ParameterizedTest(name = "charge {0}, progress {1}, chambered {2}: {3}")
  @CsvSource({
    "20, 0, false, prime seat ram",
    "0, 0, false, charge prime seat ram",
    "0, 1, false, seat ram",
    "5, 2, true, ram",
    "5, 0, true, ''"
  })
  @DisplayName(
      "a muzzle loader picks up where a broken reload stopped, and an empty charge adds a step")
  void muzzlePass(
      final int charge, final int progress, final boolean chambered, final String steps) {
    assertEquals(
        expected(steps),
        names(ReloadPlan.pass(TestGuns.wheellock(), state(charge, progress, chambered, false))));
  }

  @ParameterizedTest(name = "progress {0}, chambered {1}: {2}")
  @CsvSource({
    "0, false, drop insert rack",
    "0, true, drop insert",
    "1, false, insert rack",
    "1, true, insert",
    "5, true, ''"
  })
  @DisplayName("racking the slide only happens when the chamber is empty")
  void magazinePass(final int progress, final boolean chambered, final String steps) {
    assertEquals(
        expected(steps),
        names(ReloadPlan.pass(TestGuns.servicePistol(), state(0, progress, chambered, false))));
  }

  @ParameterizedTest(name = "charge {0}, progress {1}: {2}")
  @CsvSource({"0, 0, true", "3, 0, false", "0, 1, false"})
  @DisplayName("a gun needs a fresh charge only when it starts a reload with none")
  void needsCharge(final int charge, final int progress, final boolean needs) {
    assertEquals(
        needs, ReloadPlan.needsCharge(TestGuns.wheellock(), state(charge, progress, false, false)));
  }

  @ParameterizedTest(name = "{0} step, progress {1} to {2}: finishes {3}")
  @CsvSource({
    "charge, 0, 0, false",
    "none, 0, 1, false",
    "none, 2, 0, true",
    "chamber, 2, 0, true",
    "swap_magazine, 1, 0, true",
    "seat_round, 0, 0, true",
    "insert_round, 0, 0, false",
    "insert_round, 1, 1, false",
    "insert_round, 1, 0, true",
    "insert_round, 0, 1, false"
  })
  @DisplayName("a reload stops once the last step of its pass is done")
  void finishes(final String step, final int before, final int after, final boolean finishes) {
    final ReloadStep done =
        step.equals(ReloadStep.CHARGE)
            ? ReloadStep.charge(Optional.empty())
            : TestGuns.step(step, StepAction.valueOf(step.toUpperCase(Locale.ROOT)));
    assertEquals(
        finishes,
        ReloadPlan.finishes(done, state(1, before, false, false), state(1, after, false, false)));
  }

  @ParameterizedTest(name = "{0}, chambered {1}: loads the chamber {2}")
  @CsvSource({
    "revolver, false, true",
    "revolver, true, false",
    "shotgun, false, false",
    "servicePistol, false, false",
    "wheellock, false, false"
  })
  @DisplayName("only a by-hand gun with no rack step loads rounds straight into its chamber")
  void loadsChamber(final String gun, final boolean chambered, final boolean loads) {
    final GunSpec spec =
        switch (gun) {
          case "revolver" -> TestGuns.revolver();
          case "shotgun" -> TestGuns.shotgun();
          case "servicePistol" -> TestGuns.servicePistol();
          default -> TestGuns.wheellock();
        };
    assertEquals(loads, ReloadPlan.loadsChamber(spec, state(0, 0, chambered, false)));
  }

  @ParameterizedTest(name = "feed {0}, chambered {1}: room {2}")
  @CsvSource({"0, false, 5", "3, false, 2", "3, true, 2", "5, true, 0", "7, false, 0"})
  @DisplayName("a tube holds its capacity, and the chambered round is extra")
  void room(final int feed, final boolean chambered, final int room) {
    final GunState state =
        state(0, 0, chambered, false)
            .withFeed(feed == 0 ? List.of() : List.of(new ItemStack(Items.IRON_NUGGET, feed)));
    assertEquals(room, ReloadPlan.room(TestGuns.shotgun().stats(), state));
  }

  @ParameterizedTest(name = "empty reload {0}, chamber empty {1}: {2}")
  @CsvSource({"40, true, 40", "40, false, 30", "0, true, 30", "0, false, 30"})
  @DisplayName("an empty reload takes its own time when the gun has one")
  void totalTicks(final int emptyTicks, final boolean chamberEmpty, final int ticks) {
    final GunStats stats =
        new GunStats(
            Map.of(GunStat.RELOAD_TICKS, 30.0, GunStat.EMPTY_RELOAD_TICKS, (double) emptyTicks));
    assertEquals(ticks, ReloadPlan.totalTicks(stats, chamberEmpty));
  }

  @ParameterizedTest(name = "{0}s at x{1} over {2} steps: {3} ticks a step")
  @CsvSource({
    "8, 1, 3, 53",
    "8, 1.33, 3, 71",
    "6.75, 1, 3, 45",
    "0, 1, 3, 1",
    "8, 0.5, 3, 53",
    "-2, 1, 3, 1",
    "1.5, 1, 2, 15",
    "2, 1, 0, 40"
  })
  @DisplayName("the steps share the reload time, stretched by wear")
  void stepTicks(final float seconds, final double stretch, final int steps, final int ticks) {
    assertEquals(ticks, ReloadPlan.stepTicks(seconds, stretch, steps));
  }

  @ParameterizedTest(name = "{0} ticks: {1}s")
  @CsvSource({"130, 6.5", "0, 0", "30, 1.5"})
  @DisplayName("ticks turn into seconds at twenty a second")
  void seconds(final int ticks, final float seconds) {
    assertEquals(seconds, ReloadPlan.seconds(ticks), 1.0E-6F);
  }

  @ParameterizedTest(name = "{0} ticks used of {1}: {2}")
  @CsvSource({"0, 53, false", "52, 53, false", "53, 53, true", "106, 53, true", "54, 53, false"})
  @DisplayName("a step ends each time its length has passed")
  void stepEnds(final int used, final int step, final boolean ends) {
    assertEquals(ends, ReloadPlan.stepEnds(used, step));
  }

  @ParameterizedTest(name = "reloading {0}, other hand attacks {1}: {2}")
  @CsvSource({
    "true, true, true",
    "true, false, false",
    "false, true, false",
    "false, false, false"
  })
  @DisplayName("an attack with the other hand pauses a reload in progress")
  void pausedBy(final boolean reloading, final boolean attacks, final boolean paused) {
    assertEquals(paused, ReloadPlan.pausedBy(reloading, attacks));
  }

  @ParameterizedTest(name = "{0} with {1} fed, chambered {2}: room for {3}, racks {4}")
  @CsvSource({
    "shotgun, 3, true, 2, false",
    "shotgun, 3, false, 2, true",
    "shotgun, 0, false, 5, false",
    "revolver, 3, true, 2, false",
    "revolver, 3, false, 3, false"
  })
  @DisplayName(
      "an empty chamber is racked from the feed, or takes a round itself with no rack step")
  void insertableAndRacks(
      final String gun,
      final int feed,
      final boolean chambered,
      final int insertable,
      final boolean racks) {
    final GunSpec spec = gun.equals("shotgun") ? TestGuns.shotgun() : TestGuns.revolver();
    final GunState state = state(0, 0, chambered, false).withFeed(TestItems.feed(feed));
    assertEquals(insertable, ReloadPlan.insertable(spec, spec.stats(), state));
    assertEquals(racks, ReloadPlan.racks(spec, state));
  }

  @ParameterizedTest(name = "{0}, {1} fed, chambered {2}, {3} carried, all at once {4}: {5} steps")
  @CsvSource({
    "servicePistol, 0, false, 40, false, 3",
    "servicePistol, 3, true, 40, false, 2",
    "shotgun, 0, false, 40, false, 6",
    "shotgun, 0, false, 2, false, 3",
    "shotgun, 3, true, 40, false, 2",
    "revolver, 0, false, 40, false, 6",
    "revolver, 0, false, 40, true, 1"
  })
  @DisplayName("the steps left count one for each round loaded by hand and one for each other step")
  void stepsLeft(
      final String gun,
      final int feed,
      final boolean chambered,
      final int rounds,
      final boolean allAtOnce,
      final int steps) {
    final GunSpec spec =
        switch (gun) {
          case "shotgun" -> TestGuns.shotgun();
          case "revolver" -> TestGuns.revolver();
          default -> TestGuns.servicePistol();
        };
    final GunState state = state(0, 0, chambered, false).withFeed(TestItems.feed(feed));
    assertEquals(steps, ReloadPlan.stepsLeft(spec, spec.stats(), state, rounds, allAtOnce));
  }

  @ParameterizedTest(name = "{0} used of {1} a step: {2} left")
  @CsvSource({"0, 10, 10", "10, 10, 10", "13, 10, 7", "9, 10, 1"})
  @DisplayName("the ticks left run to the end of the step under way")
  void ticksLeft(final int used, final int step, final int left) {
    assertEquals(left, ReloadPlan.ticksLeft(used, step));
  }
}
