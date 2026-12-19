package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import java.util.Set;

public final class Specificity {

  private Specificity() {}

  public static boolean moreSpecific(final Set<Condition> first, final Set<Condition> second) {
    return covers(first, second) && !covers(second, first);
  }

  public static boolean exclusive(final Set<Condition> first, final Set<Condition> second) {
    return first.stream()
        .anyMatch(
            one -> second.stream().anyMatch(other -> one.excludes(other) || other.excludes(one)));
  }

  public static boolean tie(final Set<Condition> first, final Set<Condition> second) {
    return !exclusive(first, second)
        && !moreSpecific(first, second)
        && !moreSpecific(second, first);
  }

  private static boolean covers(final Set<Condition> wider, final Set<Condition> narrower) {
    return narrower.stream()
        .allMatch(needed -> wider.stream().anyMatch(held -> held.implies(needed)));
  }
}
