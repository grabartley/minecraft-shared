package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InteractionsTest {

  private static final BlockPos POS = new BlockPos(10, 64, -3);

  @ParameterizedTest(name = "a hit at {0} {1} {2} from the centre counts: {3}")
  @CsvSource({
    "0, 0, 0, true",
    "0.5, 0.5, -0.5, true",
    "1.0, 0, 0, true",
    "0, -1.0, 0, true",
    "1.01, 0, 0, false",
    "0, 0, -2, false",
    "0, 1.5, 0, false"
  })
  void hitsBlock(final double x, final double y, final double z, final boolean counts) {
    assertEquals(counts, Interactions.hitsBlock(POS, Vec3d.ofCenter(POS).add(x, y, z)));
  }
}
