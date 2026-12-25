package com.grahambartley.shared.guns.client;

import java.util.Collection;

public final class CounterRoom {

  static final int SUBTITLES_BOTTOM = 30;
  static final int SUBTITLES_GAP = 3;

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

  public static int subtitleLift() {
    return subtitleLift(onRight());
  }

  static int subtitleLift(final int counterHeight) {
    return Math.max(0, counterHeight + SUBTITLES_GAP - SUBTITLES_BOTTOM);
  }
}
