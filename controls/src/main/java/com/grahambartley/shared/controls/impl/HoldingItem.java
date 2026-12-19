package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.Objects;
import net.minecraft.item.Item;

public record HoldingItem(Class<? extends Item> type) implements Condition {

  public HoldingItem {
    Objects.requireNonNull(type, "type");
  }

  @Override
  public boolean holds(final Situation situation) {
    return situation.holdingItem(type);
  }

  @Override
  public boolean implies(final Condition other) {
    return other instanceof HoldingItem(final Class<? extends Item> wider)
        && wider.isAssignableFrom(type);
  }
}
