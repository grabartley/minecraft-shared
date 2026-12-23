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

  @ParameterizedTest(name = "{0}, {1} is on the scroller track: {2}")
  @CsvSource({
    "140, 10, true",
    "151.9, 63.9, true",
    "152, 10, false",
    "139.9, 10, false",
    "140, 9.9, false",
    "140, 64, false"
  })
  void theScrollerTrackIsAsTallAsTheList(final double x, final double y, final boolean over) {
    assertEquals(over, WIDE.overScroller(x, y));
  }

  @ParameterizedTest(name = "{0}, {1}: scroller {2}, choice {3}")
  @CsvSource({"50, 30, true, ", "50, 10, false, ", "100, 10, false, 0", "100, 64, false, "})
  void theScrollerCanSitAnywhereBesideTheList(
      final double x, final double y, final boolean over, final Integer index) {
    final ListGeometry apart = new ListGeometry(new ChoiceListLayout(100, 10, 2, 3, 50, 30));

    assertEquals(over, apart.overScroller(x, y));
    assertEquals(expected(index), apart.indexAt(6, 0, x, y));
    assertEquals(0.5, apart.amountForDrag(57, 7.5), 1.0e-9);
  }

  @ParameterizedTest(name = "scrolled {0}, pressed at {1} holds {2} down the scroller")
  @CsvSource({
    "0, 10, 0",
    "0, 24.9, 14.9",
    "0, 25, 7.5",
    "1, 49, 0",
    "1, 48.9, 7.5",
    "0.5, 29, -0.5",
    "0.5, 35.5, 6"
  })
  void theScrollerIsHeldWhereItWasPressed(final double amount, final double y, final double grip) {
    assertEquals(grip, WIDE.gripAt(amount, y), 1.0e-9);
  }

  @ParameterizedTest(name = "dragged to {0} is {1}, drawn {2} down")
  @CsvSource({"0, 0, 0", "17.5, 0, 0", "37, 0.5, 19", "56.5, 1, 39", "900, 1, 39"})
  void theScrollerFollowsTheMouse(final double y, final double amount, final int offset) {
    assertEquals(amount, WIDE.amountForDrag(y, 7.5), 1.0e-9);
    assertEquals(offset, WIDE.scrollerOffset(amount));
  }
}
