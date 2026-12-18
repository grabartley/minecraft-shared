package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum WaterRule implements StringIdentifiable {
  NONE("none"),
  LOSE_ROUND("lose_round"),
  JAM("jam");

  public static final Codec<WaterRule> CODEC = StringIdentifiable.createCodec(WaterRule::values);

  private final String key;

  WaterRule(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
