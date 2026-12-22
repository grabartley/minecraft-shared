package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BloomTest {

  private static final double EXACT = 1.0E-9;

  @ParameterizedTest(name = "hip {0}, moving {1}: room {2}")
  @CsvSource({"3, 5, 2", "3, 3, 0", "5, 3, 0", "0, 0, 0"})
  @DisplayName("bloom has room up to the moving spread and never below nothing")
  void room(final double hip, final double moving, final double room) {
    assertEquals(room, Bloom.room(hip, moving), EXACT);
  }

  @ParameterizedTest(name = "bloom {0}, aim share {1}: {2}")
  @CsvSource({"0, 0, 0.5", "1, 0, 1.5", "0, 1, 0", "1, 1, 1", "0, 0.5, 0.25", "1.8, 0, 2"})
  @DisplayName("each hip shot adds 0.5 degrees up to the room, and aimed shots add none")
  void afterShot(final double bloom, final double aimShare, final double after) {
    assertEquals(after, Bloom.afterShot(bloom, 0.5, aimShare, 2.0), EXACT);
  }

  @ParameterizedTest(name = "{0} degrees, {1} ticks later: {2}")
  @CsvSource({"2, 0, 2", "2, 5, 1", "2, 10, 0", "2, 40, 0", "1, 1, 0.8", "2, -3, 2"})
  @DisplayName("bloom shrinks by 4 degrees a second and stops at nothing")
  void recovered(final double bloom, final long ticks, final double left) {
    assertEquals(left, Bloom.recovered(bloom, 4.0, ticks), EXACT);
  }

  @ParameterizedTest(name = "hip {0}, bloom {1}, moving {2}: {3}")
  @CsvSource({"3, 0, 5, 3", "3, 1, 5, 4", "3, 4, 5, 5", "5, 1, 5, 5", "5, 1, 3, 5"})
  @DisplayName("bloom widens the hip spread, never past the moving spread")
  void hip(final double hip, final double bloom, final double moving, final double spread) {
    assertEquals(spread, Bloom.hip(hip, bloom, moving), EXACT);
  }
}
