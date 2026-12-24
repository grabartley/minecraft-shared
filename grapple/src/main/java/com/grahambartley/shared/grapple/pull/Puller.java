package com.grahambartley.shared.grapple.pull;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public record Puller(Vec3d feet, Vec3d middle, double gravity, int lagTicks) {

  private static final int TICKS_TO_ANSWER = 1;
  private static final float MILLIS_PER_TICK = 50.0F;

  public static Puller of(final ServerPlayerEntity player) {
    return new Puller(
        player.getPos(),
        player.getBoundingBox().getCenter(),
        player.getFinalGravity(),
        lagTicks(player.networkHandler.getLatency()));
  }

  public static int lagTicks(final int latencyMillis) {
    return TICKS_TO_ANSWER + MathHelper.ceil(Math.max(0, latencyMillis) / MILLIS_PER_TICK);
  }

  Puller answeringIn(final int ticks) {
    return new Puller(feet, middle, gravity, Math.max(lagTicks, ticks));
  }

  int ticksSeenLate() {
    return lagTicks - TICKS_TO_ANSWER;
  }

  Vec3d carriedAt(final Vec3d velocity) {
    return velocity.add(0.0, Math.max(0.0, gravity), 0.0);
  }
}
