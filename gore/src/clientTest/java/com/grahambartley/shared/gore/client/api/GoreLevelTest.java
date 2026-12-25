package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GoreLevelTest {

  @ParameterizedTest(name = "{0} is {1}")
  @CsvSource({"FULL, full", "REDUCED, reduced", "OFF, off"})
  @DisplayName("each level has a lower-case id that finds it again")
  void idsRoundTrip(final GoreLevel level, final String id) {
    assertEquals(id, level.id());
    assertEquals(Optional.of(level), GoreLevel.byId(id));
  }

  @ParameterizedTest(name = "\"{0}\"")
  @ValueSource(strings = {"", "FULL", "none", "reduce", " off"})
  @DisplayName("an unknown id finds no level")
  void unknownIds(final String id) {
    assertEquals(Optional.empty(), GoreLevel.byId(id));
  }
}
