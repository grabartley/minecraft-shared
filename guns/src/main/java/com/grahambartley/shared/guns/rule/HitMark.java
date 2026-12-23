package com.grahambartley.shared.guns.rule;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public enum HitMark {
  HIT,
  HEADSHOT,
  KILL;

  public static Optional<HitMark> of(
      final boolean aliveBefore, final boolean aliveAfter, final boolean hurt, final boolean head) {
    if (!aliveBefore) {
      return Optional.empty();
    }
    if (!aliveAfter) {
      return Optional.of(KILL);
    }
    if (!hurt) {
      return Optional.empty();
    }
    return Optional.of(head ? HEADSHOT : HIT);
  }

  public static Optional<HitMark> strongest(
      final Optional<HitMark> one, final Optional<HitMark> other) {
    return Stream.concat(one.stream(), other.stream()).max(Comparator.naturalOrder());
  }
}
