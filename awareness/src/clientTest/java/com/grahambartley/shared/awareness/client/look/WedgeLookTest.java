package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessState;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WedgeLookTest {

  private record Seen(String name, int value, double distance) {}

  @Test
  void suspiciousIsSolidWithAnOutline() {
    assertEquals(1.0F, WedgeLook.fillAlpha(AwarenessState.SUSPICIOUS));
    assertTrue(WedgeLook.outlined(AwarenessState.SUSPICIOUS));
  }

  @Test
  void searchingIsFortyPercentWithAnOutline() {
    assertEquals(0.4F, WedgeLook.fillAlpha(AwarenessState.SEARCHING));
    assertTrue(WedgeLook.outlined(AwarenessState.SEARCHING));
  }

  @Test
  void alertedIsSolidWithNoOutline() {
    assertEquals(1.0F, WedgeLook.fillAlpha(AwarenessState.ALERTED));
    assertFalse(WedgeLook.outlined(AwarenessState.ALERTED));
  }

  @ParameterizedTest
  @CsvSource({
    "-1.0, 1.0",
    "0.0, 1.0",
    "2.5, 0.5",
    "5.0, 0.0",
    "7.5, 0.5",
    "10.0, 1.0",
    "15.0, 0.0",
    "19.0, 0.8",
    "20.0, 1.0",
    "100.0, 1.0"
  })
  void flashesTwiceAtAQuarterSecondEachWay(final float ticks, final float alpha) {
    assertEquals(alpha, WedgeLook.flashAlpha(ticks), 1.0e-5F);
  }

  @ParameterizedTest
  @CsvSource({"1.0, -1", "0.0, 0", "0.5, 0x80", "2.0, -1", "-1.0, 0"})
  void packsAlphaIntoTheTopByte(final float alpha, final int top) {
    final int argb = WedgeLook.argb(0x123456, alpha);
    assertEquals(0x123456, argb & 0xFFFFFF);
    assertEquals(top & 0xFF, argb >>> 24);
  }

  @Test
  void showsTheHighestFirstThenTheNearest() {
    final List<Seen> shown =
        WedgeLook.shown(
            List.of(
                new Seen("far", 50, 30.0), new Seen("top", 90, 40.0), new Seen("near", 50, 5.0)),
            Seen::value,
            Seen::distance);
    assertEquals(List.of("top", "near", "far"), shown.stream().map(Seen::name).toList());
  }

  @Test
  void showsAtMostEight() {
    final List<Seen> many =
        IntStream.range(0, 12).mapToObj(i -> new Seen("w" + i, i + 1, 10.0)).toList();
    final List<Seen> shown = WedgeLook.shown(many, Seen::value, Seen::distance);
    assertEquals(8, shown.size());
    assertEquals(12, shown.get(0).value());
    assertEquals(5, shown.get(7).value());
  }

  @ParameterizedTest
  @CsvSource({
    "0.0, NONE",
    "4.0, NONE",
    "-4.0, NONE",
    "4.01, UP",
    "30.0, UP",
    "-4.01, DOWN",
    "-30.0, DOWN"
  })
  void pointsOnlyWhenMoreThanFourBlocksAboveOrBelow(
      final double dy, final WedgeLook.Chevron chevron) {
    assertEquals(chevron, WedgeLook.Chevron.of(dy));
  }
}
