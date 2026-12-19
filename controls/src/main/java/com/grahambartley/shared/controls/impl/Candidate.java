package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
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
