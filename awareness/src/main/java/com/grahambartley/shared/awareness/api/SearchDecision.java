package com.grahambartley.shared.awareness.api;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

final class SearchDecision {

  private SearchDecision() {}

  static Choice next(final Facts facts) {
    if (facts.following()) {
      return Choice.FOLLOW;
    }
    return facts.inSight() ? Choice.STOP : Choice.CARRY_ON;
  }

  static Optional<UUID> quarry(final Collection<Candidate> candidates) {
    Candidate best = null;
    for (final Candidate candidate : candidates) {
      if ((candidate.following() || candidate.searches())
          && (best == null || candidate.value() > best.value())) {
        best = candidate;
      }
    }
    return Optional.ofNullable(best).map(Candidate::player);
  }

  record Facts(boolean following, boolean inSight) {}

  record Candidate(UUID player, double value, boolean following, boolean searches) {}

  enum Choice {
    FOLLOW,
    STOP,
    CARRY_ON
  }
}
