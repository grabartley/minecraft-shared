package com.grahambartley.shared.guns.client;

record CounterSegments(int count, int roundsEach, int width) {

  static final int GAP = 1;
  static final int NARROWEST = 2;

  static CounterSegments of(final int capacity, final int width) {
    final int rounds = Math.max(1, capacity);
    final int most = (width + GAP) / (NARROWEST + GAP);
    final int each = Math.ceilDiv(rounds, most);
    return new CounterSegments(Math.ceilDiv(rounds, each), each, width);
  }

  int start(final int segment) {
    return segment * (width + GAP) / count;
  }

  int end(final int segment) {
    return start(segment + 1) - GAP;
  }

  int lit(final int loaded) {
    return Math.min(count, Math.ceilDiv(Math.max(0, loaded), roundsEach));
  }
}
