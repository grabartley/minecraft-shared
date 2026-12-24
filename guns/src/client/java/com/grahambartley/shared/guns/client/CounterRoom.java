package com.grahambartley.shared.guns.client;

public final class CounterRoom {

  private CounterRoom() {}

  public static int onRight() {
    return onRight(AmmoCounter.showsOnRight());
  }

  static int onRight(final boolean shown) {
    return shown ? CounterPanel.HEIGHT : 0;
  }
}
