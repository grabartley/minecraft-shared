package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.FlashPayload;

final class Flash {

  static final int TICKS = 2;
  static final float SHRINK = 0.5F;

  private final FlashPayload payload;
  private final float roll;
  private int age;
  private boolean inHand;

  Flash(final FlashPayload payload, final float roll) {
    this.payload = payload;
    this.roll = roll;
  }

  FlashPayload payload() {
    return payload;
  }

  float roll() {
    return roll;
  }

  void tick() {
    age++;
  }

  boolean over() {
    return age >= TICKS;
  }

  float halfWidth(final float tickDelta) {
    return payload.size() / 2.0F * (1.0F - SHRINK * Math.min(1.0F, (age + tickDelta) / TICKS));
  }

  void drawnInHand() {
    inHand = true;
  }

  boolean floats(final boolean handDrawnLater) {
    return payload.barrel().isEmpty() || !inHand && !handDrawnLater;
  }
}
