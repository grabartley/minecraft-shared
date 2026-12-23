package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum ImpactKind implements StringIdentifiable {
  STONE("stone"),
  WOOD("wood"),
  METAL("metal"),
  RICOCHET("ricochet"),
  GLASS("glass"),
  DIRT("dirt"),
  WATER("water");

  public static final Codec<ImpactKind> CODEC = StringIdentifiable.createCodec(ImpactKind::values);

  private final String key;

  ImpactKind(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
