package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class WedgeOrderTest {

  private record Seen(String name, int value, double distance) {}

  @Test
  void showsTheHighestFirstThenTheNearest() {
    final List<Seen> shown =
        WedgeOrder.shown(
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
    final List<Seen> shown = WedgeOrder.shown(many, Seen::value, Seen::distance);
    assertEquals(8, shown.size());
    assertEquals(12, shown.get(0).value());
    assertEquals(5, shown.get(7).value());
  }
}
