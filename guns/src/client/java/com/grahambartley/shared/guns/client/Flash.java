package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.FlashPayload;

final class Flash {

  static final int TICKS = 2;
  static final float SHRINK = 0.5F;
  static final float WIDEST = 0.5F;

  private final FlashPayload payload;
  private final float roll;
  private final ShownTime time = new ShownTime(TICKS);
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
    time.tick();
  }

  void see(final float tickDelta) {
    time.see(tickDelta);
  }

  boolean over(final float tickDelta) {
    return time.over(tickDelta);
  }

  float halfWidth(final float tickDelta, final float distance, final float zoom) {
    return Math.min(
        payload.size() / 2.0F * (1.0F - SHRINK * time.share(tickDelta)), WIDEST * distance / zoom);
  }

  void drawnInHand() {
    inHand = true;
  }

  boolean floats(final boolean handDrawnLater) {
    return payload.barrel().isEmpty() || !inHand && !handDrawnLater;
  }
}
