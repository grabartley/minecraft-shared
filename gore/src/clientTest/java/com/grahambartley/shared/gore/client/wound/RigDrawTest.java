package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RigDrawTest {

  @ParameterizedTest(name = "{0}: cubes {1}, children {2}")
  @CsvSource({"SKIP, false, false", "CHILDREN, false, true", "ALL, true, true"})
  @DisplayName("each draw choice says whether a bone's cubes and its children are drawn")
  void draws(final RigDraw draw, final boolean cubes, final boolean descends) {
    assertEquals(cubes, draw.cubes());
    assertEquals(descends, draw.descends());
  }
}
