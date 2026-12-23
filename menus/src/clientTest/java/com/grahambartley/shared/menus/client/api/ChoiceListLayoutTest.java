package com.grahambartley.shared.menus.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChoiceListLayoutTest {

  @Test
  void theListIsAsBigAsItsCells() {
    final ChoiceListLayout layout = new ChoiceListLayout(123, 16, 2, 3, 156, 16);

    assertEquals(32, layout.listWidth());
    assertEquals(54, layout.listHeight());
  }

  @ParameterizedTest
  @CsvSource({"0, 3", "1, 0", "-1, 3"})
  void aListWithNoCellsIsRefused(final int columns, final int rows) {
    assertThrows(
        IllegalArgumentException.class, () -> new ChoiceListLayout(0, 0, columns, rows, 0, 0));
  }
}
