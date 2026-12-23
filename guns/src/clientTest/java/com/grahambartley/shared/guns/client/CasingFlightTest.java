package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CasingFlightTest {

  private record Floor(double wall, boolean water) implements CasingFlight.Room {

    @Override
    public Vec3d moved(final Vec3d from, final Vec3d move) {
      return new Vec3d(Math.min(move.x, wall - from.x), Math.max(move.y, -from.y), move.z);
    }

    @Override
    public boolean wet(final Vec3d at) {
      return water;
    }
  }

  private static final Floor OPEN = new Floor(1_000.0, false);
  private static final Vec3d THROWN = new Vec3d(0.14, 0.16, 0.0);

  private static CasingFlight thrown() {
    return new CasingFlight(new Vec3d(0.0, 1.3, 0.0), THROWN);
  }

  private static List<Float> clinks(final CasingFlight flight, final CasingFlight.Room room) {
    final List<Float> clinks = new ArrayList<>();
    for (int tick = 0; tick < CasingFlight.LIES_TICKS; tick++) {
      final float clink = flight.tick(room);
      if (clink > 0.0F) {
        clinks.add(clink);
      }
    }
    return clinks;
  }

  @Test
  @DisplayName("a casing clinks as it bounces, more quietly each time, then lies still")
  void bounces() {
    final CasingFlight flight = thrown();
    final List<Float> clinks = clinks(flight, OPEN);
    assertTrue(clinks.size() >= 2, "clinks " + clinks);
    assertTrue(clinks.getFirst() > clinks.getLast() && clinks.getFirst() <= 1.0F);
    assertTrue(flight.resting());
    assertEquals(0.0, flight.at(1.0F).y, 1.0E-9);
    assertEquals(CasingFlight.FLAT, flight.spin(0.5F));
  }

  @Test
  @DisplayName("a casing that hits a wall bounces back off it")
  void wall() {
    final CasingFlight flight = thrown();
    clinks(flight, new Floor(0.5, false));
    assertTrue(flight.at(1.0F).x < 0.5);
  }

  @Test
  @DisplayName("a casing under water sinks slowly and makes no clink")
  void water() {
    final CasingFlight dry = thrown();
    final CasingFlight wet = thrown();
    for (int tick = 0; tick < 10; tick++) {
      dry.tick(OPEN);
      assertEquals(0.0F, wet.tick(new Floor(1_000.0, true)));
    }
    assertTrue(wet.at(1.0F).y > dry.at(1.0F).y);
    assertEquals(List.of(), clinks(wet, new Floor(1_000.0, true)));
  }

  @ParameterizedTest(name = "after {0} ticks: alpha {1}, over {2}")
  @CsvSource({"0, 1, false", "60, 1, false", "65, 0.5, false", "70, 0, true"})
  @DisplayName("a casing stays solid for 3 seconds, then fades out and is gone")
  void fades(final int ticks, final float alpha, final boolean over) {
    final CasingFlight flight = thrown();
    for (int tick = 0; tick < ticks; tick++) {
      flight.tick(OPEN);
    }
    assertEquals(alpha, flight.alpha(0.0F), 1.0E-6F);
    assertEquals(over, flight.over());
  }

  @Test
  @DisplayName("a casing moves smoothly between ticks")
  void between() {
    final CasingFlight flight = thrown();
    flight.tick(OPEN);
    assertEquals(0.07, flight.at(0.5F).x, 1.0E-9);
    assertFalse(flight.resting());
  }
}
