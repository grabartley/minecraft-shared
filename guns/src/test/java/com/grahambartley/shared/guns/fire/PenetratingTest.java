package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PenetratingTest {

  private static final Penetrating.Pass NEAR = pass(2);
  private static final Penetrating.Pass MIDDLE = pass(4);
  private static final Penetrating.Pass FAR = pass(6);
  private static final List<Penetrating.Pass> PASSES = List.of(NEAR, MIDDLE, FAR);

  private static Penetrating.Pass pass(final int z) {
    return new Penetrating.Pass(new BlockPos(0, 0, z), new Vec3d(0.5, 0.5, z));
  }

  @ParameterizedTest(name = "stopped {0} blocks out: {1} passes in front")
  @CsvSource({"1, 0", "2, 0", "3, 1", "4, 1", "5, 2", "7, 3", "Infinity, 3"})
  @DisplayName("only the blocks passed in front of where the shot stopped count")
  void before(final double stop, final int kept) {
    final Vec3d from = new Vec3d(0.5, 0.5, 0.0);
    assertEquals(PASSES.subList(0, kept), Penetrating.before(PASSES, from, stop));
  }

  @ParameterizedTest(name = "penetrable {0}, passed {1}, most {2}: {3}")
  @CsvSource({
    "true, 0, 2, true",
    "true, 1, 2, true",
    "true, 2, 2, false",
    "false, 0, 2, false",
    "true, 0, 0, false"
  })
  @DisplayName("a shot passes at most 2 penetrable blocks and stops at any other block")
  void passes(final boolean penetrable, final int passed, final int most, final boolean passes) {
    assertEquals(passes, Penetrating.passes(penetrable, passed, most));
  }
}
