package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Situation;
import java.util.List;
import java.util.Optional;

public final class KeyChoice {

  private KeyChoice() {}

  public static <T> List<T> winners(final List<Candidate<T>> onKey, final Situation situation) {
    final List<Candidate<T>> holding =
        onKey.stream().filter(candidate -> candidate.holds(situation)).toList();
    return holding.stream()
        .filter(
            candidate ->
                holding.stream()
                    .noneMatch(
                        other ->
                            Specificity.moreSpecific(other.conditions(), candidate.conditions())))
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
}
