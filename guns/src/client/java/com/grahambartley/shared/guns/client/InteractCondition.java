package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.function.BooleanSupplier;

record InteractCondition(BooleanSupplier offHandLight) implements Condition {

  @Override
  public boolean holds(final Situation situation) {
    return GunKeys.GUN_IN_MAIN_HAND.holds(situation)
        || (GunKeys.HOLDING_GUN.holds(situation) && offHandLight.getAsBoolean());
  }

  @Override
  public boolean implies(final Condition other) {
    return equals(other) || GunKeys.HOLDING_GUN.implies(other);
  }
}
