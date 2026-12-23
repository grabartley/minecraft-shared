package com.grahambartley.shared.guns.rule;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public enum HitMark {
  HIT,
  HEADSHOT,
  KILL;

  public static Optional<HitMark> of(
      final float healthBefore, final float healthAfter, final boolean alive, final boolean head) {
    if (healthBefore <= 0.0F) {
      return Optional.empty();
    }
    if (!alive) {
      return Optional.of(KILL);
    }
    if (healthAfter >= healthBefore) {
      return Optional.empty();
    }
    return Optional.of(head ? HEADSHOT : HIT);
  }

  public static Optional<HitMark> strongest(
      final Optional<HitMark> one, final Optional<HitMark> other) {
    return Stream.concat(one.stream(), other.stream()).max(Comparator.naturalOrder());
  }
}
