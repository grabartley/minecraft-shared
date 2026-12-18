package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum Feed implements StringIdentifiable {
  MUZZLE("muzzle"),
  MAGAZINE("magazine"),
  BY_HAND("by_hand");

  public static final Codec<Feed> CODEC = StringIdentifiable.createCodec(Feed::values);

  private final String key;

  Feed(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
