package com.grahambartley.shared.menus.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StationGridTest {

  @Test
  void holdsEveryCellOfItsRows() {
    assertEquals(6, new StationGrid(1, 3, 2).size());
  }

  @ParameterizedTest
  @CsvSource({"-1, 3, 3", "0, 0, 3", "0, 3, 0"})
  void refusesAGridThatCannotExist(final int firstSlot, final int width, final int height) {
    assertThrows(IllegalArgumentException.class, () -> new StationGrid(firstSlot, width, height));
  }
}
