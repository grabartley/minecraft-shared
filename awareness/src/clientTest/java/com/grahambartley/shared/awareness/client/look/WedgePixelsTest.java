package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.client.look.WedgePixels.Cell;
import com.grahambartley.shared.awareness.client.look.WedgePixels.Run;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WedgePixelsTest {

  private record At(int x, int y) {}

  @Test
  void fillsEveryPixelWhoseCentreIsInsideTheWedge() {
    final Triangle shortest = new Triangle(0.0F, -42.0F, -6.0F, -36.0F, 6.0F, -36.0F);

    assertEquals(
        List.of(
            new Run(-42, -1, 1, Cell.FILL),
            new Run(-41, -2, 2, Cell.FILL),
            new Run(-40, -3, 3, Cell.FILL),
            new Run(-39, -4, 4, Cell.FILL),
            new Run(-38, -5, 5, Cell.FILL),
            new Run(-37, -6, 6, Cell.FILL)),
        WedgePixels.runs(shortest, false));
  }

  @ParameterizedTest
  @CsvSource({"0, 6", "0, 18", "37, 6", "37, 18", "90, 12", "135, 18", "-160, 9", "180, 18"})
  void theOutlineClosesTheFillOff(final float yaw, final float length) {
    final Map<At, Cell> cells = cells(WedgePixels.runs(wedge(yaw, length), true));

    cells.forEach(
        (at, cell) -> {
          if (cell == Cell.FILL) {
            for (final At next : neighbours(at)) {
              assertTrue(cells.containsKey(next), "fill at " + at + " touches the outside");
            }
          }
        });
    assertTrue(cells.containsValue(Cell.FILL));
    assertTrue(cells.containsValue(Cell.OUTLINE));
  }

  @ParameterizedTest
  @CsvSource({"0, 6", "45, 18", "-120, 12"})
  void anUnoutlinedWedgeIsAllFill(final float yaw, final float length) {
    final Map<At, Cell> cells = cells(WedgePixels.runs(wedge(yaw, length), false));

    assertFalse(cells.isEmpty());
    assertFalse(cells.containsValue(Cell.OUTLINE));
  }

  @Test
  void aQuarterTurnTurnsTheSameCells() {
    final Map<At, Cell> ahead = cells(WedgePixels.runs(wedge(0.0F, 18.0F), true));
    final Map<At, Cell> right = cells(WedgePixels.runs(wedge(90.0F, 18.0F), true));

    final Map<At, Cell> turned = new HashMap<>();
    ahead.forEach((at, cell) -> turned.put(new At(-at.y() - 1, at.x()), cell));
    assertEquals(turned, right);
  }

  @Test
  void runsNeverOverlapOrSitSideBySideWithTheSameCell() {
    final List<Run> runs = WedgePixels.runs(wedge(37.0F, 18.0F), true);

    for (int i = 1; i < runs.size(); i++) {
      final Run before = runs.get(i - 1);
      final Run run = runs.get(i);
      assertTrue(run.fromX() < run.toX());
      if (before.y() == run.y()) {
        assertTrue(before.toX() <= run.fromX());
        if (before.toX() == run.fromX()) {
          assertNotEquals(before.cell(), run.cell());
        }
      }
    }
  }

  private static Triangle wedge(final float yaw, final float length) {
    return WedgeGeometry.wedge(0.0F, 0.0F, yaw, length);
  }

  private static Map<At, Cell> cells(final List<Run> runs) {
    final Map<At, Cell> cells = new HashMap<>();
    for (final Run run : runs) {
      for (int x = run.fromX(); x < run.toX(); x++) {
        assertNull(cells.put(new At(x, run.y()), run.cell()));
      }
    }
    return cells;
  }

  private static List<At> neighbours(final At at) {
    return List.of(
        new At(at.x() - 1, at.y()),
        new At(at.x() + 1, at.y()),
        new At(at.x(), at.y() - 1),
        new At(at.x(), at.y() + 1));
  }
}
