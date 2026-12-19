package com.grahambartley.shared.controls;

public interface Condition {

  boolean holds(Situation situation);

  default boolean implies(final Condition other) {
    return equals(other);
  }

  default boolean excludes(final Condition other) {
    return false;
  }
}
