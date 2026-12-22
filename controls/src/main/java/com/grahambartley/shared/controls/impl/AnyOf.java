package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.Set;

public record AnyOf(Set<Condition> parts) implements Condition {

  public AnyOf {
    parts = Set.copyOf(parts);
    if (parts.isEmpty()) {
      throw new IllegalArgumentException("anyOf needs at least one condition");
    }
  }

  @Override
  public boolean holds(final Situation situation) {
    return parts.stream().anyMatch(part -> part.holds(situation));
  }

  @Override
  public boolean implies(final Condition other) {
    return parts.stream().allMatch(part -> Specificity.implies(part, other));
  }

  @Override
  public boolean excludes(final Condition other) {
    return parts.stream().allMatch(part -> Specificity.excludes(part, other));
  }
}
