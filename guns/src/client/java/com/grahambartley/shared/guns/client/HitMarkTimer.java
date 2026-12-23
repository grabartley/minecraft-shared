package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.rule.HitMark;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

final class HitMarkTimer {

  static final int SHOWN_TICKS = 6;

  @Nullable private HitMark mark;
  private int left;

  void show(final HitMark next) {
    if (mark == null || next.compareTo(mark) >= 0) {
      mark = next;
      left = SHOWN_TICKS;
    }
  }

  void tick() {
    if (mark != null && --left <= 0) {
      reset();
    }
  }

  void reset() {
    mark = null;
    left = 0;
  }

  Optional<HitMark> shown() {
    return Optional.ofNullable(mark);
  }
}
