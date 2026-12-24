package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum TriggerControls implements StringIdentifiable {
  HOLD("hold"),
  PRESS("press");

  public static final Codec<TriggerControls> CODEC =
      StringIdentifiable.createCodec(TriggerControls::values);

  private final String key;

  TriggerControls(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
