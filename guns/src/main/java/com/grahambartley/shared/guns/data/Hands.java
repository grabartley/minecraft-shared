package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum Hands implements StringIdentifiable {
  ONE("one"),
  TWO("two");

  public static final Codec<Hands> CODEC = StringIdentifiable.createCodec(Hands::values);

  private final String key;

  Hands(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
