package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TracerLinesTest {

  @ParameterizedTest(name = "{0} of 40 ticks: alpha {1}, over {2}")
  @CsvSource({"0, 1, false", "20, 1, false", "30, 0.5, false", "39, 0.05, false", "40, 0, true"})
  @DisplayName("a tracer stays solid for half its time, then fades out and ends")
  void fades(final int age, final float alpha, final boolean over) {
    TracerLines.Line line =
        new TracerLines.Line(Vec3d.ZERO, new Vec3d(1.0, 0.0, 0.0), 40, 0xFFB347);
    for (int tick = 0; tick < age; tick++) {
      line = line.older();
    }
    assertEquals(alpha, line.alpha(0.0F), 1.0E-5F);
    assertEquals(over, line.over());
  }
}
