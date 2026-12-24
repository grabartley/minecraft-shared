package com.grahambartley.shared.grapple.pull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.grahambartley.shared.grapple.api.GrappleArrival;
import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrapplePull;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PullSessionTest {

  private static final Vec3d START = new Vec3d(0.5, 64.0, 0.5);
  private static final BlockPos BLOCK = new BlockPos(20, 64, 0);
  private static final Surroundings CLEAR = new Surroundings(true, true, false, () -> true);
  private static final Surroundings SNEAKING = new Surroundings(true, true, true, () -> true);

  private static Puller at(final Vec3d feet) {
    return new Puller(feet, feet.add(0.0, 0.9, 0.0), 0.08, 1);
  }

  private static PullSession beginning(final GrappleArrival arrival, final boolean sneaking) {
    final Vec3d target = Vec3d.ofCenter(BLOCK);
    return PullSession.beginning(
        new GrapplePull(
            Identifier.of("test", "pull"), BLOCK, target, arrival, 1.5, 0.15, 32.0, false),
        arrival == GrappleArrival.ONTO_LEDGE
            ? new LedgeRoute(Vec3d.ofBottomCenter(BLOCK.up()), Direction.EAST, 0.6)
            : new ShortRoute(target),
        at(START),
        sneaking);
  }

  private static PullSession onward(final PullStep step) {
    return assertInstanceOf(PullStep.Onward.class, step).session();
  }

  private static void assertEnds(final GrappleEnding ending, final PullStep step) {
    assertEquals(new PullStep.Over(ending), step);
  }

  @Test
  @DisplayName("a pull speeds up from one tick to the next")
  void speedsUp() {
    final PullSession begun = beginning(GrappleArrival.SHORT_OF_TARGET, false);
    final PullStep.Onward first =
        assertInstanceOf(PullStep.Onward.class, begun.step(at(START), CLEAR));
    final PullStep.Onward second =
        assertInstanceOf(PullStep.Onward.class, first.session().step(at(START), CLEAR));
    assertEquals(0.15, first.velocity().subtract(0.0, 0.08, 0.0).length(), 1.0e-6);
    assertEquals(0.30, second.velocity().subtract(0.0, 0.08, 0.0).length(), 1.0e-6);
  }

  @Test
  @DisplayName("a pull short of its target arrives beside the block")
  void arrivesShort() {
    assertEnds(
        GrappleEnding.ARRIVED,
        beginning(GrappleArrival.SHORT_OF_TARGET, false)
            .step(at(Vec3d.ofCenter(BLOCK).subtract(1.5, 0.9, 0.0)), CLEAR));
  }

  @Test
  @DisplayName("a pull onto a ledge arrives on top of the block, and not beside it")
  void arrivesOnTop() {
    final PullSession pull = beginning(GrappleArrival.ONTO_LEDGE, false);
    final Vec3d top = Vec3d.ofBottomCenter(BLOCK.up());
    assertInstanceOf(PullStep.Onward.class, pull.step(at(top.subtract(1.0, 1.0, 0.0)), CLEAR));
    assertEnds(GrappleEnding.ARRIVED, pull.step(at(top), CLEAR));
  }

  @Test
  @DisplayName("a ledge somebody has filled in is not arrived at")
  void noRoomToLand() {
    final Surroundings filled = new Surroundings(true, true, false, () -> false);
    PullSession pull = beginning(GrappleArrival.ONTO_LEDGE, false);
    final Puller there = at(Vec3d.ofBottomCenter(BLOCK.up()));
    pull = onward(pull.step(there, filled));
    for (int tick = 0; tick < 19; tick++) {
      pull = onward(pull.step(there, filled));
    }
    assertEnds(GrappleEnding.BLOCKED, pull.step(there, filled));
  }

  @ParameterizedTest
  @EnumSource(GrappleArrival.class)
  @DisplayName("a pull that gets no closer for 20 ticks is blocked")
  void blocked(final GrappleArrival arrival) {
    PullSession pull = beginning(arrival, false);
    for (int tick = 0; tick < 19; tick++) {
      pull = onward(pull.step(at(START), CLEAR));
    }
    assertEnds(GrappleEnding.BLOCKED, pull.step(at(START), CLEAR));
  }

  @Test
  @DisplayName("a pull that only creeps closer runs out of time")
  void outOfTime() {
    PullSession pull = beginning(GrappleArrival.SHORT_OF_TARGET, false);
    final int allowed = pull.remainingTicks();
    for (int tick = 1; tick < allowed; tick++) {
      pull = onward(pull.step(at(START.add(tick * 0.06, 0.0, 0.0)), CLEAR));
    }
    assertEnds(
        GrappleEnding.OUT_OF_TIME, pull.step(at(START.add(allowed * 0.06, 0.0, 0.0)), CLEAR));
  }

  @Test
  @DisplayName("a pull ends when its block is gone")
  void targetGone() {
    assertEnds(
        GrappleEnding.TARGET_GONE,
        beginning(GrappleArrival.SHORT_OF_TARGET, false)
            .step(at(START), new Surroundings(true, false, false, () -> true)));
  }

  @Test
  @DisplayName("a pull ends when its player is in another dimension")
  void changedDimension() {
    assertEnds(
        GrappleEnding.CHANGED_DIMENSION,
        beginning(GrappleArrival.SHORT_OF_TARGET, false)
            .step(at(START), new Surroundings(false, true, false, () -> true)));
  }

  @Test
  @DisplayName("a pull ends when its player starts to sneak")
  void sneaks() {
    assertEnds(
        GrappleEnding.SNEAKED,
        beginning(GrappleArrival.SHORT_OF_TARGET, false).step(at(START), SNEAKING));
  }

  @Test
  @DisplayName("a player already sneaking has to let go and sneak again to end it")
  void sneaksAgain() {
    final PullSession held =
        onward(beginning(GrappleArrival.SHORT_OF_TARGET, true).step(at(START), SNEAKING));
    final PullSession released = onward(held.step(at(START), CLEAR));
    assertEnds(GrappleEnding.SNEAKED, released.step(at(START), SNEAKING));
  }
}
