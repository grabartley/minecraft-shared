package com.grahambartley.shared.testmod.client;

public final class MarkerTooltip {

  private MarkerTooltip() {}

  public static String line(int count) {
    return count == 1 ? "One marker" : count + " markers";
  }
}
