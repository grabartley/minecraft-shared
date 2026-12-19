package com.grahambartley.shared.controls;

import java.util.Objects;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;

public final class Conditions {

  private Conditions() {}

  public static Condition inWorld() {
    return InWorld.INSTANCE;
  }

  public static Condition screen(final Class<?> type) {
    return new ScreenOpen(Objects.requireNonNull(type, "type"));
  }

  public static Condition holding(final TagKey<Item> tag) {
    return new Holding(Objects.requireNonNull(tag, "tag"));
  }
}
