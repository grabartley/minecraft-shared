package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum FailureKind implements StringIdentifiable {
  MISFIRE("misfire"),
  JAM("jam");

  public static final Codec<FailureKind> CODEC =
      StringIdentifiable.createCodec(FailureKind::values);

  private final String key;

  FailureKind(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
