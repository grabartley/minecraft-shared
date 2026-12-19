package com.grahambartley.shared.controls;

import java.util.Objects;
import java.util.Set;

public record Candidate<T>(T binding, Set<Condition> conditions) {

  public Candidate {
    Objects.requireNonNull(binding, "binding");
    conditions = Set.copyOf(conditions);
  }

  public boolean holds(final Situation situation) {
    return conditions.stream().allMatch(condition -> condition.holds(situation));
  }
}
