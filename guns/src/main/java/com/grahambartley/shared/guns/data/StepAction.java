package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum StepAction implements StringIdentifiable {
  NONE("none"),
  SPEND_CHARGE("spend_charge"),
  SEAT_ROUND("seat_round"),
  SWAP_MAGAZINE("swap_magazine"),
  CHAMBER("chamber"),
  INSERT_ROUND("insert_round");

  public static final Codec<StepAction> CODEC = StringIdentifiable.createCodec(StepAction::values);

  private final String key;

  StepAction(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
