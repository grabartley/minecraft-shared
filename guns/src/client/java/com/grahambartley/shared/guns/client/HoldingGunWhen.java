package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.function.BooleanSupplier;

public record HoldingGunWhen(BooleanSupplier also) implements Condition {

  @Override
  public boolean holds(final Situation situation) {
    return GunKeys.HOLDING_GUN.holds(situation) && also.getAsBoolean();
  }

  @Override
  public boolean implies(final Condition other) {
    return equals(other) || GunKeys.HOLDING_GUN.implies(other);
  }
}
