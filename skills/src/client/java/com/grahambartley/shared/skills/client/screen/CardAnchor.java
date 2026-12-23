package com.grahambartley.shared.skills.client.screen;

public record CardAnchor(int left, int right, int top) {

  private static final int ABOVE_CURSOR = 12;

  public static CardAnchor mouse(final int x, final int y) {
    return new CardAnchor(x, x, y - ABOVE_CURSOR);
  }
}
