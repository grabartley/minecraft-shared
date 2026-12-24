package com.grahambartley.shared.skills.client.api;

public record PowerBarSpace(
    int width, int height, int slots, boolean offHandOnRight, boolean indicatorOnRight) {

  public PowerBarSpace withoutBottom(final int taken) {
    return new PowerBarSpace(width, height - taken, slots, offHandOnRight, indicatorOnRight);
  }
}
