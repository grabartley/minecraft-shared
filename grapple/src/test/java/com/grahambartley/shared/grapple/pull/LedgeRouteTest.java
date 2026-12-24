package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrappleLedge;
import com.grahambartley.shared.grapple.api.GrapplePull;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LedgeRouteTest {

  private static final Vec3d STANDING = new Vec3d(0.5, 70.0, 0.5);
  private static final LedgeRoute ROUTE = new LedgeRoute(STANDING, Direction.EAST, 0.6);
  private static final Identifier ID = Identifier.of("test", "pull");
  private static final GrappleLedge LEDGE =
      new GrappleLedge(new BlockPos(0, 69, 0), STANDING, STANDING);
  private static final Surroundings CLEAR = new Surroundings(true, true, false, () -> true);
  private static final double ROOF_EDGE = STANDING.x + 0.8;
  private static final double UNDER_ROOF = STANDING.y - 1.0 - 1.8;
  private static final double GRAVITY = 0.08;

  private static Puller at(final Vec3d feet, final int lag) {
    return new Puller(feet, feet.add(0.0, 0.9, 0.0), GRAVITY, lag);
  }

  private static int answeredIn(final int pingTicks) {
    return Puller.lagTicks(pingTicks * 50);
  }

  private static boolean inTheRoof(final Vec3d feet) {
    return feet.x < ROOF_EDGE && feet.y > UNDER_ROOF && feet.y < STANDING.y;
  }

  private static Vec3d moved(final Vec3d feet, final Vec3d velocity) {
    final double raised = feet.y + velocity.y;
    final boolean levelWithRoof = feet.x < ROOF_EDGE;
    final double height =
        levelWithRoof && feet.y <= UNDER_ROOF
            ? Math.min(raised, UNDER_ROOF)
            : levelWithRoof && feet.y >= STANDING.y ? Math.max(raised, STANDING.y) : raised;
    final Vec3d across = new Vec3d(feet.x + velocity.x, height, feet.z + velocity.z);
    return inTheRoof(across) ? new Vec3d(ROOF_EDGE, across.y, across.z) : across;
  }

  private static List<Vec3d> fly(
      final Vec3d from,
      final double topSpeed,
      final double acceleration,
      final int lag,
      final int knownPing) {
    final int answeredIn = answeredIn(knownPing);
    final GrapplePull pull = GrapplePull.onto(ID, LEDGE, topSpeed, acceleration, 64.0);
    final List<Vec3d> path = new ArrayList<>(List.of(from));
    PullSession session = PullSession.beginning(pull, ROUTE, at(from, answeredIn), false);
    while (true) {
      final Puller seen = at(path.get(Math.max(0, path.size() - 1 - lag)), answeredIn);
      switch (session.step(seen, CLEAR)) {
        case PullStep.Over over -> {
          assertEquals(GrappleEnding.ARRIVED, over.ending(), "at speed " + topSpeed);
          return path;
        }
        case PullStep.Onward onward -> {
          session = onward.session();
          path.add(moved(path.getLast(), onward.velocity()));
        }
      }
    }
  }

  @ParameterizedTest
  @CsvSource({
    "24.0, 60.0, 0.5, 2.0, 0.5",
    "1.4, 47.0, 0.5, 2.0, 0.5",
    "15.0, 55.0, 12.0, 1.5, 0.15",
    "8.0, 60.0, 0.5, 0.3, 0.05",
    "3.0, 69.0, 3.0, 3.0, 3.0"
  })
  @DisplayName("a player below goes up in front of the roof, without touching it")
  void clearsTheEdge(
      final double x, final double y, final double z, final double top, final double pull) {
    Vec3d feet = new Vec3d(x, y, z);
    for (int tick = 0; !ROUTE.reaches(at(feet, 1), PullSpeed.at(tick, top, pull)); tick++) {
      feet = feet.add(ROUTE.velocity(at(feet, 1), PullSpeed.at(tick, top, pull)));
      assertFalse(inTheRoof(feet), "went into the roof at " + feet);
    }
  }

  @ParameterizedTest
  @CsvSource({"0, 0", "1, 1", "2, 2", "4, 4", "8, 8", "4, 0", "8, 0", "1, 8"})
  @DisplayName("a player reaches the ledge in time whatever their ping, known or not")
  void reachesItWithLag(final int lag, final int knownPing) {
    for (final double speed : new double[] {0.3, 0.8, 1.5, 2.0, 3.0}) {
      fly(new Vec3d(18.0, 55.0, 0.5), speed, speed / 4.0, lag, knownPing);
      fly(new Vec3d(18.0, 70.0, 4.0), speed, speed / 4.0, lag, knownPing);
      fly(new Vec3d(12.0, 85.0, -6.0), speed, speed / 4.0, lag, knownPing);
      fly(new Vec3d(2.5, 60.0, 5.0), speed, speed / 4.0, lag, knownPing);
      fly(new Vec3d(1.1, 60.0, 0.5), speed, speed / 4.0, lag, knownPing);
      fly(new Vec3d(-1.5, 60.0, 3.0), speed, speed / 4.0, lag, knownPing);
    }
  }

  @ParameterizedTest
  @CsvSource({"0", "1", "2", "4", "8"})
  @DisplayName("a player is not carried far past the ledge, whatever their ping")
  void doesNotOvershoot(final int lag) {
    for (final double speed : new double[] {0.8, 2.0, 3.0}) {
      final double highest =
          fly(new Vec3d(14.0, 52.0, 0.5), speed, speed / 4.0, lag, lag).stream()
              .mapToDouble(Vec3d::getY)
              .max()
              .orElseThrow();
      assertTrue(highest < STANDING.y + 2.0, "went up to " + highest + " at speed " + speed);
    }
  }

  @ParameterizedTest
  @CsvSource({"20.0, -13.0", "24.0, 0.0", "14.0, 19.0"})
  @DisplayName("24 blocks at a top speed of 2 take less than a second")
  void underASecond(final double across, final double up) {
    final Vec3d from = STANDING.add(across, up, 0.0);
    assertTrue(from.distanceTo(STANDING) > 23.5);
    assertTrue(fly(from, 2.0, 0.5, 0, 0).size() < 20);
  }

  @Test
  @DisplayName("a player below the edge has not arrived, however close they are")
  void notFromBelow() {
    assertFalse(ROUTE.reaches(at(STANDING.add(0.0, -0.01, 0.0), 1), 2.0));
    assertTrue(ROUTE.reaches(at(STANDING, 1), 0.0));
  }

  @ParameterizedTest
  @CsvSource({"0.29, 0.1, true", "0.31, 0.1, false", "1.9, 2.0, true", "2.1, 2.0, false"})
  @DisplayName("a player arrives once the last tick of the pull would bring them there")
  void arrives(final double away, final double speed, final boolean arrived) {
    assertEquals(arrived, ROUTE.reaches(at(STANDING.add(away, 0.0, 0.0), 1), speed));
  }

  @Test
  @DisplayName("a pull down onto a ledge is not capped, since it lands the player itself")
  void fastDescent() {
    final Vec3d velocity = ROUTE.velocity(at(STANDING.add(0.0, 20.0, 0.0), 1), 2.0);
    assertEquals(-2.0, velocity.y, 1.0e-6);
  }

  @Test
  @DisplayName(
      "a pull is never faster than Minecraft can send, so it never jumps the rest of the way")
  void neverFasterThanSent() {
    final Vec3d far = STANDING.add(0.0, 40.0, 0.0);
    assertEquals(3.9, ROUTE.velocity(at(far, 1), 10.0).length(), 1.0e-6);
    assertFalse(ROUTE.reaches(at(STANDING.add(0.0, 4.0, 0.0), 1), 10.0));
  }

  @ParameterizedTest
  @CsvSource({"3.0, 60.0, true", "0.6, 60.0, true", "-1.0, 60.0, false", "-1.0, 70.0, true"})
  @DisplayName("a side is open to a player out in front of it, or above it")
  void openTo(final double out, final double y, final boolean open) {
    assertEquals(open, ROUTE.isOpenTo(new Vec3d(STANDING.x + out, y, 0.5)));
  }

  @Test
  @DisplayName("a pull with no speed moves nobody")
  void noSpeed() {
    assertEquals(Vec3d.ZERO, ROUTE.velocity(at(STANDING.add(5.0, 0.0, 0.0), 1), 0.0));
  }
}
