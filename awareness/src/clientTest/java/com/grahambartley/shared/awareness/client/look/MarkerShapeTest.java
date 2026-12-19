package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.level.AwarenessState;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MarkerShapeTest {

  @ParameterizedTest
  @CsvSource({"CALM, NONE", "SUSPICIOUS, DIAMOND", "SEARCHING, QUESTION", "ALERTED, EXCLAMATION"})
  void eachStateHasItsShape(final AwarenessState state, final MarkerShape shape) {
    assertEquals(shape, MarkerShape.of(state));
  }
}
