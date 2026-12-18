package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceSourceTest {

  @ParameterizedTest(name = "rigged {0}, vanilla model {1}")
  @CsvSource({"true, true, RIG", "true, false, RIG", "false, true, VANILLA", "false, false, NONE"})
  @DisplayName("a rigged body throws a piece of its rig, else a vanilla model throws its own")
  void of(final boolean rigged, final boolean vanillaModel, final PieceSource source) {
    assertEquals(source, PieceSource.of(rigged, vanillaModel));
  }
}
