package com.grahambartley.shared.menus.client.list;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.menus.client.api.ChoiceListLayout;
import java.util.OptionalInt;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ListGeometryTest {

  private static final ListGeometry WIDE =
      new ListGeometry(new ChoiceListLayout(100, 10, 2, 3, 140, 10));
  private static final ListGeometry NARROW =
      new ListGeometry(new ChoiceListLayout(100, 10, 1, 3, 120, 10));

  private static OptionalInt expected(final Integer index) {
    return index == null ? OptionalInt.empty() : OptionalInt.of(index);
  }

  @ParameterizedTest(name = "{0} choices hide {1} rows in 2 columns and {2} in 1")
  @CsvSource({"0, 0, 0", "3, 0, 0", "4, 0, 1", "6, 0, 3", "7, 1, 4", "8, 1, 5", "9, 2, 6"})
  void rowsThatDoNotFitAreHidden(final int count, final int wide, final int narrow) {
    assertEquals(wide, WIDE.hiddenRows(count));
    assertEquals(narrow, NARROW.hiddenRows(count));
  }

  @ParameterizedTest(name = "{0} choices scrolled {1} start at row {2}")
  @CsvSource({"6, 0, 0", "9, 0, 0", "9, 0.2, 0", "9, 0.5, 1", "9, 0.8, 2", "9, 1, 2"})
  void theFirstRowIsTheNearestOne(final int count, final double amount, final int row) {
    assertEquals(row, WIDE.firstRow(count, amount));
  }

  @ParameterizedTest(name = "{0} choices scrolled {1} at {2}, {3} is {4}")
  @CsvSource({
    "6, 0, 100, 10, 0",
    "6, 0, 115.9, 27.9, 0",
    "6, 0, 116, 10, 1",
    "6, 0, 100, 28, 2",
    "6, 0, 131.9, 63.9, 5",
    "6, 0, 99.9, 10, ",
    "6, 0, 132, 10, ",
    "6, 0, 100, 9.9, ",
    "6, 0, 100, 64, ",
    "5, 0, 116, 46, ",
    "9, 1, 100, 10, 4",
    "9, 1, 100, 46, 8",
    "9, 1, 116, 46, "
  })
  void aPointFindsTheChoiceUnderIt(
      final int count, final double amount, final double x, final double y, final Integer index) {
    assertEquals(expected(index), WIDE.indexAt(count, amount, x, y));
  }

  @ParameterizedTest(name = "one column at {0}, {1} is {2}")
  @CsvSource({"100, 10, 0", "100, 46, 2", "116, 10, "})
  void aSingleColumnWorksTheSameWay(final double x, final double y, final Integer index) {
    assertEquals(expected(index), NARROW.indexAt(5, 0, x, y));
  }

  @ParameterizedTest(name = "{0}, {1}: scroller {2}, panel {3}")
  @CsvSource({
    "140, 10, true, true",
    "151.9, 63.9, true, true",
    "152, 10, false, false",
    "139.9, 10, false, true",
    "100, 10, false, true",
    "99.9, 10, false, false",
    "140, 9.9, false, false",
    "140, 64, false, false"
  })
  void theScrollerIsPartOfThePanel(
      final double x, final double y, final boolean scroller, final boolean panel) {
    assertEquals(scroller, WIDE.overScroller(x, y));
    assertEquals(panel, WIDE.overPanel(x, y));
  }

  @ParameterizedTest(name = "dragged to {0} is {1}, drawn {2} down")
  @CsvSource({"0, 0, 0", "17.5, 0, 0", "37, 0.5, 19", "56.5, 1, 39", "900, 1, 39"})
  void theScrollerFollowsTheMouseByItsMiddle(
      final double y, final double amount, final int offset) {
    assertEquals(amount, WIDE.amountForDrag(y), 1.0e-9);
    assertEquals(offset, WIDE.scrollerOffset(WIDE.amountForDrag(y)));
  }
}
