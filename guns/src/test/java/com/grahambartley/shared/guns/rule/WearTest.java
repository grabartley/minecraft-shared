package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.api.Fouling;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WearTest {

  private static final Wear PISTOL = new Wear(10, 8, 33, true, 10, 10, 60);
  private static final Wear SERVICE = new Wear(60, 0, 0, true, 2, 1, 15);

  @ParameterizedTest(name = "shot {0}: {1}")
  @CsvSource({
    "0, CLEAN",
    "1, CLEAN",
    "10, CLEAN",
    "11, FOULED",
    "18, FOULED",
    "19, CHOKED",
    "40, CHOKED"
  })
  @DisplayName("ten shots are clean, the next eight fouled, and the rest choked")
  void stages(final int shots, final Fouling fouling) {
    assertEquals(fouling, PISTOL.fouling(shots));
  }

  @ParameterizedTest(name = "shot {0} at {1}%: {2}")
  @CsvSource({
    "10, 33, 1.0",
    "11, 33, 1.04125",
    "14, 33, 1.165",
    "18, 33, 1.33",
    "30, 33, 1.33",
    "18, 0, 1.0",
    "18, 100, 2.0"
  })
  @DisplayName("a fouled reload grows evenly to the penalty at the last fouled shot")
  void reloadStretch(final int shots, final int percent, final double stretch) {
    final Wear wear = new Wear(10, 8, percent, true, 10, 10, 60);
    assertEquals(stretch, wear.reloadStretch(shots), 1.0E-9);
  }

  @Test
  @DisplayName("a gun with no fouled stage never stretches its reload")
  void noFouledStage() {
    assertEquals(1.0, SERVICE.reloadStretch(200), 1.0E-9);
  }

  @ParameterizedTest(name = "next shot {0}, failures {1}: {2}")
  @CsvSource({
    "18, true, 0.0",
    "19, true, 0.1",
    "20, true, 0.2",
    "24, true, 0.6",
    "40, true, 0.6",
    "19, false, 0.0",
    "40, false, 0.0"
  })
  @DisplayName("a choked gun fails from 10% and 10 points a shot to 60%, unless failures are off")
  void flintlockFailures(final int nextShot, final boolean failures, final double chance) {
    final Wear wear = new Wear(10, 8, 33, failures, 10, 10, 60);
    assertEquals(chance, wear.failureChance(nextShot), 1.0E-9);
  }

  @ParameterizedTest(name = "next shot {0}: {1}")
  @CsvSource({"1, 0.0", "60, 0.0", "61, 0.02", "62, 0.03", "74, 0.15", "75, 0.15", "500, 0.15"})
  @DisplayName("a modern gun is clean for 60 shots, then jams from 2% rising 1% a shot to 15%")
  void modernFailures(final int nextShot, final double chance) {
    assertEquals(chance, SERVICE.failureChance(nextShot), 1.0E-9);
  }

  @ParameterizedTest(name = "start {0}, step {1}, shot {2}: {3}")
  @CsvSource({"50, 30, 19, 0.5", "50, 30, 21, 1.0", "0, 0, 24, 0.0", "100, 0, 19, 1.0"})
  @DisplayName("the failure chance never passes certainty")
  void failureSettings(final int start, final int step, final int nextShot, final double chance) {
    final Wear wear = new Wear(10, 8, 33, true, start, step, 100);
    assertEquals(chance, wear.failureChance(nextShot), 1.0E-9);
  }

  @ParameterizedTest(name = "shot {0}: {1}")
  @CsvSource({"0, 0.0", "12, 0.5", "18, 0.75", "24, 1.0", "40, 1.0"})
  @DisplayName("the wear bar fills over the clean, fouled and rising shots of a muzzle-loader")
  void pistolShare(final int shots, final double share) {
    assertEquals(share, PISTOL.share(shots), 1.0E-9);
  }

  @ParameterizedTest(name = "shot {0}: {1}")
  @CsvSource({"0, 0.0", "37, 0.5", "74, 1.0", "100, 1.0"})
  @DisplayName("the wear bar fills when a modern gun's jam chance reaches its cap")
  void serviceShare(final int shots, final double share) {
    assertEquals(share, SERVICE.share(shots), 1.0E-9);
  }

  @ParameterizedTest(name = "clean {0}, fouled {1}, failures {2}: {3}")
  @CsvSource({"0, 0, false, false", "10, 0, false, true", "0, 8, false, true", "0, 0, true, true"})
  @DisplayName("a gun wears when it has clean or fouled stages or can fail")
  void wears(final int clean, final int fouled, final boolean failures, final boolean wears) {
    assertEquals(wears, new Wear(clean, fouled, 0, failures, 0, 0, 100).wears());
  }

  @ParameterizedTest(name = "start {0}, step {1}, max {2}: {3}")
  @CsvSource({"10, 10, 60, 6", "2, 1, 15, 14", "10, 0, 60, 1", "60, 10, 60, 1", "0, 30, 100, 5"})
  @DisplayName("the rising stage lasts until the failure chance reaches its cap")
  void shotsToMax(final int start, final int step, final int max, final int shots) {
    assertEquals(shots, new Wear(0, 0, 0, true, start, step, max).shotsToMax());
  }

  @Test
  @DisplayName("wear reads every number from the gun's stats")
  void of() {
    final GunStats stats =
        new GunStats(
            Map.of(
                GunStat.CLEAN_SHOTS, 10.0,
                GunStat.FOULED_SHOTS, 8.0,
                GunStat.FOULED_RELOAD_PERCENT, 33.0,
                GunStat.FAILURES, 1.0,
                GunStat.FAILURE_START, 10.0,
                GunStat.FAILURE_STEP, 10.0,
                GunStat.FAILURE_MAX, 60.0));
    assertEquals(PISTOL, Wear.of(stats));
  }
}
