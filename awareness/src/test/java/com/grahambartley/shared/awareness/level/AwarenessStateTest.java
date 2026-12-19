package com.grahambartley.shared.awareness.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AwarenessStateTest {

  @ParameterizedTest
  @EnumSource(AwarenessState.class)
  void findsEachStateByItsOrdinal(final AwarenessState state) {
    assertEquals(state, AwarenessState.byOrdinal(state.ordinal()));
  }

  @Test
  void refusesAnUnknownOrdinal() {
    assertThrows(IllegalArgumentException.class, () -> AwarenessState.byOrdinal(4));
    assertThrows(IllegalArgumentException.class, () -> AwarenessState.byOrdinal(-1));
  }
}
