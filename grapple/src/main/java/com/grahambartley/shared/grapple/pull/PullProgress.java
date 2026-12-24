package com.grahambartley.shared.grapple.pull;

public record PullProgress(double closestApproach, int legs, int idleTicks) {

  public static final double MEANINGFUL_CLOSING = 0.05;
  public static final int IDLE_TICKS_LIMIT = 20;

  public PullProgress {
    closestApproach = Math.max(0.0, closestApproach);
    idleTicks = Math.max(0, idleTicks);
  }

  public static PullProgress startingAt(final double distance, final int legs) {
    return new PullProgress(distance, legs, 0);
  }

  public PullProgress closedTo(final double distance, final int legsLeft) {
    if (legsLeft > legs || distance <= closestApproach - MEANINGFUL_CLOSING) {
      return new PullProgress(distance, legsLeft, 0);
    }
    return new PullProgress(closestApproach, legs, idleTicks + 1);
  }

  public boolean hasStoppedFor(final int idleTicksAllowed) {
    return idleTicks >= idleTicksAllowed;
  }
}
