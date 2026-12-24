package com.grahambartley.shared.grapple.pull;

public record PullProgress(double closestApproach, int idleTicks) {

  public static final double MEANINGFUL_CLOSING = 0.05;
  public static final int IDLE_TICKS_LIMIT = 20;

  public PullProgress {
    closestApproach = Math.max(0.0, closestApproach);
    idleTicks = Math.max(0, idleTicks);
  }

  public static PullProgress startingAt(final double distance) {
    return new PullProgress(distance, 0);
  }

  public PullProgress closedTo(final double distance) {
    return distance <= closestApproach - MEANINGFUL_CLOSING
        ? new PullProgress(distance, 0)
        : new PullProgress(closestApproach, idleTicks + 1);
  }

  public boolean hasStopped() {
    return idleTicks >= IDLE_TICKS_LIMIT;
  }
}
