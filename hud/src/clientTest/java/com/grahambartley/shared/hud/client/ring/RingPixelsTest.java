package com.grahambartley.shared.hud.client.ring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.hud.client.ring.RingPixels.Part;
import com.grahambartley.shared.hud.client.ring.RingPixels.Run;
import java.util.List;
import org.junit.jupiter.api.Test;

class RingPixelsTest {

  private static final int RADIUS = 10;
  private static final int THICKNESS = 3;

  @Test
  void anEmptyRingHasNoFill() {
    assertEquals(0, count(0.0F, Part.FILL));
  }

  @Test
  void aFullRingHasNoTrack() {
    assertEquals(0, count(1.0F, Part.TRACK));
    assertEquals(count(0.0F, Part.TRACK), count(1.0F, Part.FILL));
  }

  @Test
  void progressOutsideTheRangeIsTheNearerEnd() {
    assertEquals(runs(0.0F), runs(-0.5F));
    assertEquals(runs(1.0F), runs(1.5F));
  }

  @Test
  void aQuarterFillsTheTopRightAndNothingElse() {
    assertEquals(Part.FILL, at(6, -6, 0.25F));
    assertEquals(Part.TRACK, at(6, 6, 0.25F));
    assertEquals(Part.TRACK, at(-6, 6, 0.25F));
    assertEquals(Part.TRACK, at(-6, -6, 0.25F));
  }

  @Test
  void itFillsClockwiseFromTheTop() {
    assertEquals(Part.FILL, at(0, -RADIUS, 0.01F));
    assertEquals(Part.FILL, at(6, 6, 0.5F));
    assertEquals(Part.TRACK, at(-6, 6, 0.5F));
    assertEquals(Part.FILL, at(-6, 6, 0.75F));
    assertEquals(Part.TRACK, at(-6, -6, 0.75F));
  }

  @Test
  void moreProgressNeverFillsLess() {
    int before = 0;
    for (int step = 0; step <= 40; step++) {
      final int now = count(step / 40.0F, Part.FILL);
      assertTrue(now >= before);
      before = now;
    }
  }

  @Test
  void theRingIsAsThickAsAsked() {
    for (int x = 0; x <= RADIUS + 2; x++) {
      final Part expected =
          switch (x) {
            case 8, 9, 10 -> Part.TRACK;
            case 7, 11 -> Part.EDGE;
            default -> Part.NONE;
          };
      assertEquals(expected, at(x, 0, 0.0F), "x " + x);
    }
  }

  @Test
  void theMiddleIsLeftClear() {
    assertEquals(Part.NONE, at(0, 0, 1.0F));
    assertEquals(Part.NONE, at(4, 4, 1.0F));
  }

  @Test
  void itIsTheSameOnEverySide() {
    for (int x = 0; x <= RADIUS + 1; x++) {
      for (int y = 0; y <= RADIUS + 1; y++) {
        final Part part = at(x, y, 0.0F);
        assertEquals(part, at(-x, y, 0.0F));
        assertEquals(part, at(x, -y, 0.0F));
        assertEquals(part, at(y, x, 0.0F));
      }
    }
  }

  private static int count(final float progress, final Part part) {
    return runs(progress).stream()
        .filter(run -> run.part() == part)
        .mapToInt(run -> run.toX() - run.fromX())
        .sum();
  }

  private static Part at(final int x, final int y, final float progress) {
    return runs(progress).stream()
        .filter(run -> run.y() == y && x >= run.fromX() && x < run.toX())
        .map(Run::part)
        .findFirst()
        .orElse(Part.NONE);
  }

  private static List<Run> runs(final float progress) {
    return RingPixels.runs(RADIUS, THICKNESS, progress);
  }
}
