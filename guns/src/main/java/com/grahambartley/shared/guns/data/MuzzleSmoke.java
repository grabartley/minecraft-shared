package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum MuzzleSmoke implements StringIdentifiable {
  PUFF("puff"),
  WISP("wisp");

  public static final Codec<MuzzleSmoke> CODEC =
      StringIdentifiable.createCodec(MuzzleSmoke::values);

  private final String key;

  MuzzleSmoke(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
