package com.grahambartley.shared.controls;

record ScreenOpen(Class<?> type) implements Condition {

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
