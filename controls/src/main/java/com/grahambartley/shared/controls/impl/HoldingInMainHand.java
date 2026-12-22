package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.Objects;
import net.minecraft.item.Item;

public record HoldingInMainHand(Class<? extends Item> type) implements Condition {

  public HoldingInMainHand {
    Objects.requireNonNull(type, "type");
  }

  @Override
  public boolean holds(final Situation situation) {
    return situation.holdingInMainHand(type);
  }

  @Override
  public boolean implies(final Condition other) {
    return switch (other) {
      case HoldingInMainHand(final Class<? extends Item> wider) -> wider.isAssignableFrom(type);
      case HoldingItem(final Class<? extends Item> wider) -> wider.isAssignableFrom(type);
      default -> false;
    };
  }
}
