package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import java.util.Set;

public final class Specificity {

  private Specificity() {}

  public static boolean moreSpecific(final Set<Condition> first, final Set<Condition> second) {
    return covers(first, second) && !covers(second, first);
  }

  public static boolean exclusive(final Set<Condition> first, final Set<Condition> second) {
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
