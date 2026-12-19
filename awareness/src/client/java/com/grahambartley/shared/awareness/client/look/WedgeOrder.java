package com.grahambartley.shared.awareness.client.look;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

public final class WedgeOrder {

  private WedgeOrder() {}

  public static <T> List<T> shown(
      final List<T> candidates, final ToIntFunction<T> value, final ToDoubleFunction<T> distance) {
    return candidates.stream()
        .sorted(Comparator.comparingInt(value).reversed().thenComparingDouble(distance))
        .limit(WedgeLook.MAX_SHOWN)
        .toList();
  }
}
