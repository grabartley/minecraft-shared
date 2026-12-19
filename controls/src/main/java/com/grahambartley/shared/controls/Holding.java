package com.grahambartley.shared.controls;

import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;

record Holding(TagKey<Item> tag) implements Condition {

  @Override
  public boolean holds(final Situation situation) {
    return situation.holding(tag);
  }
}
