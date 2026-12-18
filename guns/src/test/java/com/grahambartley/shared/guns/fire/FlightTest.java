package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FlightTest {

  private static final Flight PISTOL =
      Flight.of(
          new GunStats(
              Map.of(
                  GunStat.DAMAGE, 9.0,
                  GunStat.TRUE_RANGE, 16.0,
                  GunStat.SPENT_RANGE, 32.0,
                  GunStat.GRAVITY, 0.01,
                  GunStat.ARMOUR_SHARE, 0.5)));

  @Test
  @DisplayName("a flight keeps the gun's numbers from the moment it fired")
  void of() {
    assertEquals(new Flight(9, 16, 0, 32, 0.01, 1, 1, 0.5, 1, false), PISTOL);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"0, 9", "16, 9", "24, 4.5", "28, 2.25", "32, 0", "50, 0"})
  @DisplayName("a ball hits full to its true range and falls to nothing when spent")
  void blow(final double travelled, final double damage) {
    assertEquals(damage, PISTOL.blow(travelled), 1.0E-9);
  }

  @ParameterizedTest(name = "{0} blocks: {1}")
  @CsvSource({"31.9, false", "32, true", "40, true"})
  @DisplayName("a ball is spent at the gun's spent range")
  void spent(final double travelled, final boolean spent) {
    assertEquals(spent, PISTOL.spent(travelled));
  }

  @Test
  @DisplayName("a flight saves and loads the same")
  void roundTrip() {
    assertEquals(
        PISTOL,
        Flight.CODEC
            .parse(
                JsonOps.INSTANCE, Flight.CODEC.encodeStart(JsonOps.INSTANCE, PISTOL).getOrThrow())
            .getOrThrow());
  }

  @Test
  @DisplayName("a flight with no gun behind it uses the default stats")
  void none() {
    assertEquals(Flight.of(GunStats.DEFAULTS), Flight.NONE);
  }

  @Test
  @DisplayName("a gun that pierces shields says so in its flight")
  void piercesShields() {
    final Flight piercing = Flight.of(new GunStats(Map.of(GunStat.PIERCES_SHIELDS, 1.0)));
    assertTrue(piercing.piercesShields());
    assertFalse(PISTOL.piercesShields());
  }
}
