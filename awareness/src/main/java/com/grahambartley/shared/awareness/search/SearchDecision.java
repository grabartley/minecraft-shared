package com.grahambartley.shared.awareness.search;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public final class SearchDecision {

  private SearchDecision() {}

  public static Choice next(final Facts facts) {
    if (facts.following()) {
      return Choice.FOLLOW;
    }
    return facts.inSight() ? Choice.STOP : Choice.CARRY_ON;
  }

  public static Optional<UUID> quarry(final Collection<Candidate> candidates) {
    Candidate best = null;
    for (final Candidate candidate : candidates) {
      if ((candidate.following() || candidate.searches())
          && (best == null || candidate.value() > best.value())) {
        best = candidate;
      }
    }
    return Optional.ofNullable(best).map(Candidate::player);
  }

  public record Facts(boolean following, boolean inSight) {}

  public record Candidate(UUID player, double value, boolean following, boolean searches) {}

  public enum Choice {
    FOLLOW,
    STOP,
    CARRY_ON
  }
}
