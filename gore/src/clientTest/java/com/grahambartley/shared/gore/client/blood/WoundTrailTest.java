package com.grahambartley.shared.gore.client.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.GoreLevel;
import net.minecraft.client.option.ParticlesMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WoundTrailTest {

  @ParameterizedTest(name = "gore {0}, particles {1}, walked {2}: splat {3}")
  @CsvSource({
    "FULL, ALL, 0.9, false",
    "FULL, ALL, 1.0, true",
    "FULL, DECREASED, 1.4, false",
    "FULL, DECREASED, 1.5, true",
    "REDUCED, ALL, 1.9, false",
    "REDUCED, ALL, 2.0, true",
    "REDUCED, DECREASED, 3.0, true",
    "OFF, ALL, 50, false",
    "FULL, MINIMAL, 50, false"
  })
  @DisplayName("a bleeding body leaves a splat each stretch it walks, further apart on less gore")
  void due(
      final GoreLevel gore, final ParticlesMode particles, final double walked, final boolean due) {
    assertEquals(due, WoundTrail.due(gore, particles, walked * walked));
  }

  @ParameterizedTest(name = "{0} laid this tick: another {1}")
  @CsvSource({"0, true", "7, true", "8, false", "40, false"})
  @DisplayName("a crowd of bleeding bodies shares a small budget of trail splats a tick")
  void affordable(final int laid, final boolean more) {
    assertEquals(more, WoundTrail.affordable(laid));
  }
}
