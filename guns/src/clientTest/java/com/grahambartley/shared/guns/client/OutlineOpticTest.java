package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.data.GunEffects;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OutlineOpticTest {

  @ParameterizedTest(name = "optic {0}, aim {1}: {2} blocks")
  @CsvSource({"true, 1, 16", "true, 0.9, 0", "true, 0, 0", "false, 1, 0"})
  @DisplayName("an optic outlines creatures only once the gun is fully aimed")
  void range(final boolean fitted, final double aimShare, final double range) {
    final GunEffects effects =
        fitted
            ? new GunEffects(
                false,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.of(new GunEffects.Outline(16.0)),
                Optional.empty())
            : GunEffects.NONE;
    assertEquals(range, OutlineOptic.range(effects, aimShare));
  }
}
