package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import java.util.Objects;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;

public record HoldingTag(TagKey<Item> tag) implements Condition {

  public HoldingTag {
    Objects.requireNonNull(tag, "tag");
  }

  @Override
  public boolean holds(final Situation situation) {
    return situation.holdingTag(tag);
  }
}
