package com.grahambartley.shared.guns.client;

import java.util.Collection;

public final class CounterRoom {

  private CounterRoom() {}

  public static int onRight() {
    return onRight(AmmoCounter.places());
  }

  static int onRight(final Collection<CounterPlace> places) {
    return places.stream()
        .filter(CounterPlace::right)
        .mapToInt(CounterPlace::height)
        .max()
        .orElse(0);
  }
}
