package com.grahambartley.shared.guns.rule;

public final class Readiness {

  private Readiness() {}

  public static boolean drawn(final long now, final long drawnAt, final int drawTicks) {
    return now - drawnAt >= drawTicks;
  }

  public static boolean sprintReady(
      final boolean sprinting, final long now, final long sprintEndedAt, final int sprintToFire) {
    return !sprinting && now - sprintEndedAt >= sprintToFire;
  }

  public static float sprintRecovery(
      final boolean sprinting, final long now, final long sprintEndedAt, final int sprintToFire) {
    if (sprinting) {
      return 1.0F;
    }
    final long left = sprintToFire - (now - sprintEndedAt);
    return left <= 0 ? 0.0F : (float) left / sprintToFire;
  }

  public static boolean sprintedSince(final long pulledAt, final long sprintStartedAt) {
    return sprintStartedAt > pulledAt;
  }
}
