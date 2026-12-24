package com.grahambartley.shared.grapple.pull;

public record PullAnswer(double lastDistance, int ticks, boolean seen) {

  public static PullAnswer awaitedFrom(final double distance) {
    return new PullAnswer(distance, 0, false);
  }

  public PullAnswer at(final double distance) {
    return seen ? this : new PullAnswer(distance, ticks + 1, distance < lastDistance);
  }
}
