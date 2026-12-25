package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class KeyChoice {

  private KeyChoice() {}

  static <T> List<T> winners(final List<Candidate<T>> onKey, final Situation situation) {
    final List<Candidate<T>> holding =
        onKey.stream().filter(candidate -> candidate.holds(situation)).toList();
    return holding.stream()
        .filter(
            candidate ->
                holding.stream()
                    .noneMatch(other -> moreSpecific(other.conditions(), candidate.conditions())))
        .map(Candidate::binding)
        .toList();
  }

  public static <T> Optional<T> choose(
      final List<Candidate<T>> onKey, final Situation situation, final T vanillaPick) {
    final List<T> winners = winners(onKey, situation);
    if (winners.contains(vanillaPick)) {
      return Optional.of(vanillaPick);
    }
    return winners.stream().findFirst();
  }

  public static boolean moreSpecific(final Set<Condition> first, final Set<Condition> second) {
    return covers(first, second) && !covers(second, first);
  }

  static boolean exclusive(final Set<Condition> first, final Set<Condition> second) {
    return first.stream().anyMatch(one -> second.stream().anyMatch(other -> excludes(one, other)));
  }

  public static boolean tie(final Set<Condition> first, final Set<Condition> second) {
    return !exclusive(first, second)
        && !moreSpecific(first, second)
        && !moreSpecific(second, first);
  }

  static boolean implies(final Condition held, final Condition needed) {
    return held.implies(needed)
        || needed instanceof AnyOf(final Set<Condition> parts)
            && parts.stream().anyMatch(part -> implies(held, part));
  }

  static boolean excludes(final Condition one, final Condition other) {
    return one.excludes(other) || other.excludes(one);
  }

  private static boolean covers(final Set<Condition> wider, final Set<Condition> narrower) {
    return narrower.stream()
        .allMatch(needed -> wider.stream().anyMatch(held -> implies(held, needed)));
  }
}
