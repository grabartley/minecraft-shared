package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;

public enum InWorld implements Condition {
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
