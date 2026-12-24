package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ShortRouteTest {

  private static final Vec3d START = new Vec3d(0.0, 64.0, 0.0);
  private static final double TOLERANCE = 1.0e-6;
  private static final double GRAVITY = 0.08;
  private static final double[][] CLIMB = {
    {0.072, 0.134, 0.12},
    {0.144, 0.188, 0.24},
    {0.216, 0.242, 0.36},
    {0.288, 0.296, 0.48},
    {0.36, 0.35, 0.6},
    {0.432, 0.404, 0.72},
    {0.504, 0.458, 0.84},
    {0.576, 0.512, 0.96},
    {0.648, 0.566, 1.08},
    {0.72, 0.62, 1.2}
  };
  private static final double[][] DESCENT = {
    {0.054, 0.008, -0.12},
    {0.108, -0.064, -0.24},
    {0.162, -0.136, -0.36},
    {0.216, -0.208, -0.48}
  };

  private static Puller at(final Vec3d middle, final double gravity) {
    return new Puller(middle.subtract(0.0, 0.9, 0.0), middle, gravity, 1);
  }

  private static ShortRoute toward(final double x, final double y, final double z) {
    return new ShortRoute(START.add(x, y, z));
  }

  private static void assertVelocity(final Vec3d expected, final Vec3d actual) {
    assertEquals(0.0, expected.distanceTo(actual), TOLERANCE, expected + " but was " + actual);
  }

  private static void assertFlight(
      final Vec3d target, final int ticksAllowed, final int ticks, final double[][] recorded) {
    final ShortRoute route = new ShortRoute(target);
    assertEquals(ticksAllowed, route.ticksAllowed(at(START, GRAVITY), 1.5, 0.15));
    Vec3d middle = START;
    for (int tick = 0; tick < ticks; tick++) {
      final Puller puller = at(middle, GRAVITY);
      final double speed = PullSpeed.at(tick, 1.5, 0.15);
      assertEquals(false, route.reaches(puller, speed), "arrived early, on tick " + tick);
      final double[] expected = recorded[Math.min(tick, recorded.length - 1)];
      final Vec3d velocity = route.velocity(puller, speed);
      assertVelocity(new Vec3d(expected[0], expected[1], expected[2]), velocity);
      middle = middle.add(velocity).subtract(0.0, GRAVITY, 0.0);
    }
    assertEquals(true, route.reaches(at(middle, GRAVITY), 1.5));
  }

  @Test
  @DisplayName("a climb has the velocity recorded from the pull this replaces, on every tick")
  void climbsAsRecorded() {
    assertFlight(new Vec3d(12.0, 73.0, 20.0), 40, 20, CLIMB);
  }

  @Test
  @DisplayName("a descent has the velocity recorded from the pull this replaces, on every tick")
  void descendsAsRecorded() {
    assertFlight(new Vec3d(9.0, 52.0, -20.0), 61, 41, DESCENT);
  }

  @ParameterizedTest
  @CsvSource({"1.0, true", "1.75, true", "1.76, false", "8.0, false"})
  @DisplayName("a player arrives 1.75 blocks away")
  void arrives(final double distance, final boolean arrived) {
    assertEquals(arrived, toward(distance, 0.0, 0.0).reaches(at(START, 0.0), 1.5));
  }

  @Test
  @DisplayName("the pull points straight at the target")
  void straight() {
    assertVelocity(new Vec3d(0.3, 0.4, 0.0), toward(6.0, 8.0, 0.0).velocity(at(START, 0.0), 0.5));
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.1, 0.8, 4.0})
  @DisplayName("the pull has exactly the speed it is given")
  void exactSpeed(final double speed) {
    assertEquals(
        speed, toward(-9.0, 12.0, 20.0).velocity(at(START, 0.0), speed).length(), TOLERANCE);
  }

  @ParameterizedTest
  @CsvSource({"0.08, 0.08", "0.02, 0.02", "0.5, 0.5", "-0.08, 0.0", "-1.0, 0.0"})
  @DisplayName("the pull carries the gravity the client is about to take off")
  void carriesGravity(final double gravity, final double carried) {
    assertVelocity(
        new Vec3d(0.8, carried, 0.0), toward(20.0, 0.0, 0.0).velocity(at(START, gravity), 0.8));
  }

  @ParameterizedTest
  @CsvSource({"0.2, 0.2", "0.6, 0.6", "1.5, 0.6", "4.0, 0.6"})
  @DisplayName("a descent is capped, a climb and a level pull are not")
  void capsDescent(final double speed, final double descent) {
    final Puller puller = at(START, 0.0);
    assertEquals(descent, toward(4.0, -20.0, 0.0).velocity(puller, speed).length(), TOLERANCE);
    assertEquals(speed, toward(4.0, 20.0, 0.0).velocity(puller, speed).length(), TOLERANCE);
    assertEquals(speed, toward(20.0, 0.0, 0.0).velocity(puller, speed).length(), TOLERANCE);
  }

  @Test
  @DisplayName("a pull with no speed, or already there, moves nobody")
  void movesNobody() {
    assertEquals(Vec3d.ZERO, toward(0.0, 20.0, 0.0).velocity(at(START, 0.08), 0.0));
    assertEquals(Vec3d.ZERO, toward(0.0, 20.0, 0.0).velocity(at(START, 0.08), -0.5));
    assertEquals(Vec3d.ZERO, toward(1.0, 0.0, 0.0).velocity(at(START, 0.08), 0.8));
  }

  @Test
  @DisplayName("20 ticks without getting closer end a pull that stops short, whatever the ping")
  void idleTicks() {
    final Puller late = new Puller(Vec3d.ZERO, Vec3d.ZERO, 0.08, Puller.lagTicks(400));
    assertEquals(20, new ShortRoute(new Vec3d(9.0, 0.0, 0.0)).idleTicksAllowed(late));
  }
}
