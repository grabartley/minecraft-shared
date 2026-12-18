package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum FireAction implements StringIdentifiable {
  SEMI("semi"),
  AUTOMATIC("automatic"),
  BURST("burst"),
  PUMP("pump"),
  BOLT("bolt");

  public static final Codec<FireAction> CODEC = StringIdentifiable.createCodec(FireAction::values);

  private final String key;

  FireAction(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
