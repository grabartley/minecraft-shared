package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TestPlayersTest {

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, 5})
  void anOperatorLevelTheGameDoesNotHaveIsRefused(int level) {
    IllegalArgumentException refused =
        assertThrows(
            IllegalArgumentException.class, () -> TestPlayers.setOperatorLevel(null, level));

    assertTrue(refused.getMessage().contains(String.valueOf(level)));
  }
}
