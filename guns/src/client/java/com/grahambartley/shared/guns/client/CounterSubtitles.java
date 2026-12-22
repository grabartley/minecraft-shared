package com.grahambartley.shared.guns.client;

public final class CounterSubtitles {

  static final int VANILLA_BOTTOM = 30;
  static final int GAP = 3;

  private CounterSubtitles() {}

  public static int lift() {
    return AmmoCounter.showsOnRight() ? AmmoCounter.HEIGHT + GAP - VANILLA_BOTTOM : 0;
  }
}
