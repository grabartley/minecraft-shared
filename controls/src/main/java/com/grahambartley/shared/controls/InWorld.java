package com.grahambartley.shared.controls;

enum InWorld implements Condition {
  INSTANCE;

  @Override
  public boolean holds(final Situation situation) {
    return situation.inWorld();
  }

  @Override
  public boolean excludes(final Condition other) {
    return other instanceof ScreenOpen;
  }
}
