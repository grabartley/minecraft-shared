package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.WispPayload;
import net.minecraft.client.particle.Particle;
import org.jetbrains.annotations.Nullable;

final class Wisp {

  private final WispPayload payload;
  private boolean placed;
  private boolean passed;
  @Nullable private Particle particle;

  Wisp(final WispPayload payload) {
    this.payload = payload;
  }

  WispPayload payload() {
    return payload;
  }

  boolean waits() {
    return !placed;
  }

  boolean floats(final boolean handDrawnLater) {
    final boolean floats = payload.barrel().isEmpty() || !handDrawnLater || passed;
    passed = true;
    return floats;
  }

  void place(@Nullable final Particle drawn) {
    placed = true;
    particle = drawn;
  }

  void end() {
    placed = true;
    if (particle != null) {
      particle.markDead();
    }
  }

  boolean over() {
    return placed && (particle == null || !particle.isAlive());
  }
}
