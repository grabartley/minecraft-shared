package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.Objects;

public record ScreenOpen(Class<?> type) implements Condition {

  public ScreenOpen {
    Objects.requireNonNull(type, "type");
  }

  @Override
  public boolean holds(final Situation situation) {
    return situation.screen().filter(type::isAssignableFrom).isPresent();
  }

  @Override
  public boolean implies(final Condition other) {
    return other instanceof ScreenOpen(final Class<?> wider) && wider.isAssignableFrom(type);
  }

  @Override
  public boolean excludes(final Condition other) {
    return switch (other) {
      case InWorld inWorld -> true;
      case ScreenOpen(final Class<?> otherType) ->
          !type.isAssignableFrom(otherType) && !otherType.isAssignableFrom(type);
      default -> false;
    };
  }
}
